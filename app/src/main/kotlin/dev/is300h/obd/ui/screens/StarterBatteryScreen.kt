package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import dev.is300h.obd.battery.RestBand
import dev.is300h.obd.battery.RestingTrend
import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.band
import dev.is300h.obd.pid.VoltageTrendSnapshot
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.kit.HeroNumber
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.StatusTag
import kotlinx.coroutines.flow.first

/** The 12 V battery at rest: today, and over time for this car model. */
@Composable
internal fun StarterBatteryScreen(state: ObdUiState) {
    val history = state.checks.resting.filter { it.profileId == state.profile.id }.sortedByDescending { it.timestampMs }
    Page {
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
        Hint(
            "The small battery that wakes the car up. For a true reading, let the car stand for an hour or more, " +
                "plug in the adapter, and connect before you start the car. The app then measures by itself.",
        )
        SectionTitle("While the car is on")
        RunningCard(state.voltageTrend)
        SectionTitle("Over time")
        Text(RestingTrend.describe(history))
        ValueRows(history.take(20).map { reportTime(it.timestampMs) to "${Fmt.fixed(it.volts, 1)} V" })
        Hint(
            "Measured by the adapter, which can be off by a few tenths of a volt. An open door or the ignition also lowers it a little.",
        )
    }
}

@Composable
private fun RestingCard(reading: RestingVoltage) = PanelCard {
    val tint = when (reading.band) {
        RestBand.GOOD -> EvGreen
        RestBand.LOW -> Hot
        else -> Amber
    }
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        HeroNumber("${Fmt.fixed(reading.volts, 1)} V")
        StatusTag(reading.band.title, tint)
    }
    Text(reading.band.meaning)
    Text(reading.band.action)
    Hint(if (reading.demo) "Demo car, simulated and not saved" else "Measured ${reportTime(reading.timestampMs)}")
}

/** The voltage since the app connected, which shows how the car charges the battery while it is on. */
@Composable
private fun RunningCard(trend: VoltageTrendSnapshot) = PanelCard {
    Text(trend.summary())
    trend.sagV?.let { Text("Sag in this window: ${"%.2f".format(it)} V") }
    Hint(VoltageTrendSnapshot.NOTE)
}
