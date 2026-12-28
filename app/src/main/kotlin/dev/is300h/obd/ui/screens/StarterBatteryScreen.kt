package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.battery.RestBand
import dev.is300h.obd.battery.RestingTrend
import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState

/** The 12 V battery at rest: today, and over time for this car model. */
@Composable
internal fun StarterBatteryScreen(state: ObdUiState) {
    val history = state.checks.resting.filter { it.profileId == state.profile.id }.sortedByDescending { it.timestampMs }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("12 V battery", style = MaterialTheme.typography.titleMedium)
        Text(
            "The small battery that wakes the car up. For a true reading, let the car stand for an hour or more, " +
                "plug in the adapter, and connect before you start the car. The app then measures by itself.",
        )
        val now = state.checks.plugVoltage
        when {
            now == null && state.connectedName != null -> Text("This adapter did not report a voltage.")
            now != null && now.volts >= RestBand.CHARGING_V -> Text(
                "${Fmt.fixed(now.volts, 1)} V when the app connected. The car was already charging the battery, " +
                    "so this does not count as a resting reading.",
            )
            now != null -> {
                RestingCard(now)
                if (!state.checks.rested) Text("The car was in use less than an hour before, so this reading is not saved.")
            }
            history.isNotEmpty() -> RestingCard(history.first())
            else -> Text("No reading yet.")
        }
        Text("Over time", style = MaterialTheme.typography.titleSmall)
        Text(RestingTrend.describe(history))
        ValueRows(history.take(20).map { reportTime(it.timestampMs) to "${Fmt.fixed(it.volts, 1)} V" })
        Text(
            "Measured by the adapter, which can be off by a few tenths of a volt. An open door or the ignition also lowers it a little.",
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun RestingCard(reading: RestingVoltage) = Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("${Fmt.fixed(reading.volts, 1)} V · ${reading.band.title}", style = MaterialTheme.typography.titleMedium)
        Text(reading.band.meaning)
        Text(reading.band.action)
        val source = if (reading.demo) "Demo car, simulated and not saved" else "Measured ${reportTime(reading.timestampMs)}"
        Text(source, style = MaterialTheme.typography.bodySmall)
    }
}
