package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.stats.DrivingFacts
import dev.is300h.obd.stats.DrivingStats
import dev.is300h.obd.stats.SampleTrips
import dev.is300h.obd.trip.TripSummary
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.StatsPeriod
import dev.is300h.obd.ui.dayName
import dev.is300h.obd.ui.hourOfDay
import dev.is300h.obd.vehicle.VehicleProfiles

/** What the saved trips add up to: totals, records, and a few facts. */
@Composable
internal fun StatsScreen(state: ObdUiState) {
    var example by rememberSaveable { mutableStateOf(false) }
    var period by rememberSaveable { mutableStateOf(StatsPeriod.MONTH) }
    var car by rememberSaveable { mutableStateOf<String?>(null) }
    val now = remember(state.trips) { System.currentTimeMillis() }
    // Real trips always win over the example.
    val showsExample = example && state.trips.isEmpty()
    val history = remember(state.trips, showsExample) {
        if (showsExample) SampleTrips.before(now, state.profile.id) else state.trips
    }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Statistics", style = MaterialTheme.typography.titleMedium)
        if (history.isEmpty()) {
            Text("No trips yet. The app saves a trip each time it is connected to the car while you drive.")
            OutlinedButton(onClick = {
                example = true
                // The example ends yesterday, so on the first of a month "This month" would be empty.
                period = StatsPeriod.ALL
            }) { Text("Show an example") }
            return@Column
        }
        if (showsExample) {
            Text("Example numbers, not your driving.", color = MaterialTheme.colorScheme.error)
            OutlinedButton(onClick = { example = false }) { Text("Hide the example") }
        }
        Choices(StatsPeriod.entries.map { it to it.label }, period) { period = it }
        val cars = history.map { it.profileId }.distinct()
        if (cars.size > 1) {
            Choices(listOf(null to "All cars") + cars.map { it to VehicleProfiles.byId(it).displayName }, car) { car = it }
        }
        val ofCar = remember(history, car) { history.filter { car == null || it.profileId == car } }
        Results(ofCar, period, now, state)
    }
}

@Composable
private fun Results(history: List<TripSummary>, period: StatsPeriod, now: Long, state: ObdUiState) {
    val trips = remember(history, period) { period.of(history, now) }
    if (trips.isEmpty()) {
        Text("No trips in this period.")
        return
    }
    val price = state.fuelSettings
    val stats = remember(trips, history, price) { DrivingStats.of(trips, history, price.pricePerLiterIls) }
    val facts = remember(stats) { DrivingFacts.of(stats, trips, ::hourOfDay, ::dayName) }
    StatsTotals(stats, price)
    if (facts.isNotEmpty()) StatsFacts(facts)
    StatsRecords(stats)
    StatsNotes()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(options: List<Pair<T, String>>, chosen: T, onChoose: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            FilterChip(selected = value == chosen, onClick = { onChoose(value) }, label = { Text(label) })
        }
    }
}
