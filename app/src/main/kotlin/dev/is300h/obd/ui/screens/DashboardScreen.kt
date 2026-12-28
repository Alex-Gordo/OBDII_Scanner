package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.VoltageTrendSnapshot
import dev.is300h.obd.ui.ObdUiState

@Composable
internal fun DashboardScreen(state: ObdUiState) {
    val live = state.live
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Mode 01 live data", style = MaterialTheme.typography.titleMedium)
        Metric("RPM", live.rpm?.let { "%.0f".format(it) }, 0x0C, live)
        Metric("Speed", live.speedKmh?.let { "$it km/h" }, 0x0D, live)
        Metric("Coolant", live.coolantC?.let { "$it °C" }, 0x05, live)
        Metric("Intake air", live.intakeAirC?.let { "$it °C" }, 0x0F, live)
        Metric("Engine load", live.engineLoadPct?.let { "%.1f %%".format(it) }, 0x04, live)
        Metric("Throttle", live.throttlePct?.let { "%.1f %%".format(it) }, 0x11, live)
        Metric("Control module V", live.controlModuleVoltage?.let { "%.3f V".format(it) }, 0x42, live)
        Metric("Fuel level", live.fuelLevelPct?.let { "%.1f %%".format(it) }, 0x2F, live)
        Metric("Fuel rate", live.fuelRateLph?.let { "%.2f L/h".format(it) }, 0x5E, live)
        Metric("MAF", live.mafGps?.let { "%.2f g/s".format(it) }, 0x10, live)
        TwelveVoltCard(state)
    }
}

@Composable
private fun TwelveVoltCard(state: ObdUiState) {
    val trend = state.voltageTrend
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("12 V system trend", style = MaterialTheme.typography.titleSmall)
            Text(trend.summary())
            trend.sagV?.let { Text("Sag in this window: ${"%.2f".format(it)} V") }
            Text(VoltageTrendSnapshot.NOTE, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun Metric(label: String, value: String?, pid: Int, live: Mode01Decoder.LiveSample) {
    val shown = value ?: if (pid in live.noResponse) "no response" else "—"
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(shown)
        }
    }
}
