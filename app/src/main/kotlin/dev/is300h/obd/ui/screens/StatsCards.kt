package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.stats.DrivingFacts
import dev.is300h.obd.stats.DrivingStats

private const val NONE = "—"

private fun number(value: Double?, decimals: Int, unit: String) = value?.let { "${Fmt.fixed(it, decimals)} $unit" } ?: NONE

@Composable
internal fun StatsTotals(stats: DrivingStats, price: FuelSettings) = StatsCard("Totals") {
    ValueRows(
        listOf(
            "Distance" to number(stats.distanceKm, 1, "km"),
            "Trips" to stats.journeys.toString(),
            "Time driving" to (stats.movingMs?.let(DrivingFacts::duration) ?: NONE),
            "Time standing still" to (stats.standingMs?.let(DrivingFacts::duration) ?: NONE),
            "Fuel used (estimate)" to number(stats.fuelLiters, 1, "L"),
            "Fuel cost (estimate)" to (stats.fuelCostIls?.let { "₪${Fmt.fixed(it, 0)}" } ?: NONE),
            "Average use" to number(stats.consumption, 1, "L/100 km"),
            "Engine off" to "${Fmt.fixed(stats.engineOffPct, 0)}% of the distance",
            "Energy recovered (estimate)" to number(stats.recoveredWh?.div(1000), 1, "kWh"),
        ),
    )
    if (stats.fuelLiters == null) {
        Small("The car did not report its fuel use, so fuel is unknown.")
    } else if (stats.distanceKm - stats.fuelKnownKm >= 1) {
        Small("Fuel is known for ${Fmt.fixed(stats.fuelKnownKm, 0)} of ${Fmt.fixed(stats.distanceKm, 0)} km.")
    }
    if (stats.fuelCostIls != null && price.priceIsPlaceholder) Small("The fuel price is a placeholder. Set yours in Settings.")
    stats.missedKm?.takeIf { it > 0 }?.let {
        Text("About $it km more were driven while the app was not connected, according to the car's own counter.")
    }
}

@Composable
internal fun StatsFacts(facts: List<String>) = StatsCard("Did you know?") { facts.forEach { Text(it) } }

@Composable
internal fun StatsRecords(stats: DrivingStats) = StatsCard("Records") {
    val rows = listOfNotNull(
        stats.longest?.let { Triple("Longest trip", number(it.distanceKm, 1, "km"), it.startedMs) },
        stats.thriftiest?.let { Triple("Most economical trip", number(it.consumption, 1, "L/100 km"), it.startedMs) },
        stats.topSpeed?.let { Triple("Top speed", number(it.value, 0, "km/h"), it.atMs) },
        stats.hardestAccel?.let { Triple("Strongest acceleration", "+${number(it.value, 1, "km/h/s")}", it.atMs) },
        stats.hardestBrake?.let { Triple("Strongest braking", "−${number(it.value, 1, "km/h/s")}", it.atMs) },
    )
    if (rows.isEmpty()) Text("No records yet.")
    rows.forEach { (label, value, atMs) ->
        Column {
            ValueRows(listOf(label to value))
            Small(reportTime(atMs))
        }
    }
}

@Composable
internal fun StatsNotes() = Small(
    "Only trips made with the app connected are counted. A trip is added when it ends. Fuel can be off by 5 to 15%. " +
        "km/h/s is the change of speed in one second, averaged over about three, so it is a rough value. These numbers have not been checked on a real car yet.",
)

@Composable
private fun Small(text: String) = Text(text, style = MaterialTheme.typography.bodySmall)

@Composable
private fun StatsCard(title: String, content: @Composable () -> Unit) = Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}
