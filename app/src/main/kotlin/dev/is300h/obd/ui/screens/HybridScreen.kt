package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.ui.ObdUiState

@Composable
internal fun HybridScreen(state: ObdUiState) {
    val hybrid = state.hybrid
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("HV battery", style = MaterialTheme.typography.titleMedium)
        if (!state.profile.hybridSupported) {
            Text("Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h.")
            return
        }
        Text("Community-sourced, verify on the car. Profile: ${state.profile.displayName}", color = MaterialTheme.colorScheme.tertiary)
        if (state.profile.hasCentralGateway) Text("CGW note: some TNGA addresses differ. Use Terminal or Explorer if a PID stays silent.")
        Text("SOC: ${hybrid.socPercent?.let { "%.1f %% (%s)".format(it, hybrid.socSource ?: "?") } ?: "no response"}")
        Text("Pack: ${num(hybrid.packVoltageV, 1)} V · ${num(hybrid.packCurrentA, 2)} A · ${num(hybrid.packPowerKw, 2)} kW")
        Text("Min / max / pair Δ: ${fmt(hybrid.minBlockV)} / ${fmt(hybrid.maxBlockV)} / ${fmt(hybrid.deltaBlockV)}")
        if (hybrid.mixedBlockWidths) {
            Text("Raw max−min ${fmt(hybrid.rawDeltaBlockV)} (mixed 16/32 V sense blocks).", style = MaterialTheme.typography.bodySmall)
        }
        VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
        hybrid.temperaturesC.forEach { Text("${it.name}: ${"%.1f".format(it.celsius)} °C") }
        if (hybrid.blockResistancesOhm.isNotEmpty()) {
            Text("Internal resistance (community 2195): ${hybrid.blockResistancesOhm.joinToString { "%.3f Ω".format(it) }}")
        }
        if (hybrid.blockVolts.isNotEmpty()) {
            BlockChart(hybrid.blockVolts)
            hybrid.blockVolts.forEachIndexed { i, v -> Text("${hybrid.blockLabel} ${i + 1}: ${"%.3f".format(v)} V") }
        } else {
            Text("No block voltages yet.")
        }
        hybrid.pidStatus.forEach { (pid, status) -> Text("$pid: $status", style = MaterialTheme.typography.bodySmall) }
    }
}
