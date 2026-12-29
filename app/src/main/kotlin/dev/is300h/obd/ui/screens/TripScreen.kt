package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.Stat
import dev.is300h.obd.lfa.StatGrid
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.trip.TripSummary
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.ShareBar

/** The trip of this moment, and the ones before it. */
@Composable
internal fun TripScreen(state: ObdUiState, viewModel: ObdViewModel, onStats: () -> Unit) = Page {
    val live = state.tripLive
    if (live == null) Text("Connect to start a trip.", color = Silver) else LiveTrip(live)
    SectionTitle("Finished trips")
    PanelCard {
        Text(viewModel.monthFuelText(), color = Silver)
        Text("Weekly EV trend", color = Muted, fontSize = 12.sp)
        Text(viewModel.weeklyTrendText(), color = Silver)
    }
    if (state.trips.isNotEmpty()) {
        SectionTitle("Last trips")
        PanelCard { ValueRows(state.trips.takeLast(8).reversed().map(::tripLine)) }
    }
    DialButton("Statistics", onStats, Modifier.fillMaxWidth(), icon = LfaIcon.CHART)
    Hint("Engine off means driving with no r/min. Recovered energy uses community pack values and is unverified.")
}

@Composable
private fun LiveTrip(trip: TripSummary) {
    // Too short to split into a share with the engine on and one with it off.
    val tooShort = trip.distanceKm < 0.05
    HeroRow(
        HeroValue("%.1f".format(trip.distanceKm), "km", "Distance"),
        HeroValue((trip.durationMs / 60_000).toString(), "min", "Time"),
        HeroValue(if (tooShort) "—" else "%.0f".format(trip.evDistancePct), "% of distance", "Engine off", EvGreen),
    )
    ShareBar(if (tooShort) 0f else (trip.evDistancePct / 100).toFloat())
    StatGrid(
        Stat("FUEL", if (trip.fuelKnown) "%.2f".format(trip.fuelLiters) else "—", "L"),
        Stat("COST", trip.fuelCostIls?.let { "₪%.2f".format(it) } ?: "—", ""),
        Stat("AVERAGE", if (trip.fuelKnown && trip.distanceKm >= 0.5) "%.1f".format(trip.fuelLiters / trip.distanceKm * 100) else "—", "L/100"),
        Stat("ENGINE OFF", "%.0f".format(trip.evTimePct), "% of time"),
        Stat("RECOVERED", num(trip.regenWh, 0), "Wh"),
        Stat("CHARGE", "${num(trip.socStart, 0)} → ${num(trip.socEnd, 0)}", "%"),
    )
    if (trip.regenWh == null) Hint("Recovered energy appears once the car has reported the battery's current and voltage during the trip.")
    Hint(when {
        !trip.fuelKnown -> "Fuel unknown: the car has not reported it."
        "MAF" in trip.fuelSource -> "Fuel is estimated from the air that the engine takes in."
        else -> "Fuel as reported by the car."
    })
}

private fun tripLine(trip: TripSummary): Pair<String, String> {
    val cost = if (trip.fuelKnown) trip.fuelCostIls?.let { "₪%.2f".format(it) } ?: "—" else "fuel unknown"
    return reportTime(trip.startedMs) to "%.1f km · EV %.0f%% · %s".format(trip.distanceKm, trip.evDistancePct, cost)
}
