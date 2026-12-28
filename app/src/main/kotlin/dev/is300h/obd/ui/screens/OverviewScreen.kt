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
import dev.is300h.obd.pid.PowerFlow
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.ui.ObdUiState

@Composable
internal fun OverviewScreen(state: ObdUiState) {
    val live = state.live
    val hybrid = state.hybrid
    val flow = PowerFlow.compute(live, hybrid)
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Hybrid overview", style = MaterialTheme.typography.titleMedium)
        if (!state.profile.hybridSupported) {
            Text("Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h.")
            return
        }
        Text(
            "One-screen engine + hybrid view. Community PIDs, verify on the car.",
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(flow.summary)
        PowerFlowCanvas(flow)
        GaugeRow("ICE RPM", live.rpm?.let { "%.0f".format(it) } ?: "no response")
        GaugeRow("Speed", live.speedKmh?.let { "$it km/h" } ?: "—")
        GaugeRow("MG1 RPM / torque", "${num(hybrid.mg1Rpm, 0)} rpm · ${num(hybrid.mg1TorqueNm, 1)} Nm")
        GaugeRow("MG2 RPM / torque", "${num(hybrid.mg2Rpm, 0)} rpm · ${num(hybrid.mg2TorqueNm, 1)} Nm")
        GaugeRow("SOC", hybrid.socPercent?.let { "%.1f %% (%s)".format(it, hybrid.socSource ?: "?") } ?: "no response")
        GaugeRow("HV battery", "${num(hybrid.packVoltageV, 1)} V · ${num(hybrid.packCurrentA, 1)} A · ${num(hybrid.packPowerKw ?: flow.batteryKw, 2)} kW")
        GaugeRow("Charge / discharge limit", "${num(hybrid.chargeLimitKw, 1)} / ${num(hybrid.dischargeLimitKw, 1)} kW")
        Text(
            "Charge limit is negative in the Torque 2198 convention (byte/2 − 64 kW).",
            style = MaterialTheme.typography.bodySmall,
        )
        GaugeRow("MG1 / MG2 temp", "${num(hybrid.mg1TempC, 0)} / ${num(hybrid.mg2TempC, 0)} °C")
        GaugeRow("Inverter MG1 / MG2", "${num(hybrid.inverterMg1TempC, 0)} / ${num(hybrid.inverterMg2TempC, 0)} °C")
        GaugeRow("Inverter coolant", hybrid.inverterCoolantC?.let { "%.0f °C".format(it) } ?: "no response")
        GaugeRow("HV fan mode", hybrid.coolingFanMode?.toString() ?: "no response")
        VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
        if (hybrid.blockVolts.isNotEmpty()) {
            Text("Block voltages", style = MaterialTheme.typography.titleSmall)
            BlockChart(hybrid.blockVolts)
        }
        Text("Missing PIDs stay as no response. See PIDS.md.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun GaugeRow(label: String, value: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label)
            Text(value)
        }
    }
}
