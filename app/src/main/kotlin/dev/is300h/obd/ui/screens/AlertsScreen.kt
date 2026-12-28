package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.elm.NumberInput
import dev.is300h.obd.ui.NumberField
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun AlertsScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var hv by rememberSaveable { mutableStateOf(state.alertSettings.hvTempC.toString()) }
    var v12 by rememberSaveable { mutableStateOf(state.alertSettings.twelveVoltLow.toString()) }
    var delta by rememberSaveable { mutableStateOf(state.alertSettings.blockDeltaV.toString()) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Alerts", style = MaterialTheme.typography.titleMedium)
        Text("New DTCs are reported, never cleared. Hybrid thresholds use community PIDs.")
        NumberField(hv, { hv = it }, "HV temp °C")
        NumberField(v12, { v12 = it }, "12 V low")
        NumberField(delta, { delta = it }, "Block delta V")
        val hvTempC = NumberInput.positive(hv)
        val twelveVoltLow = NumberInput.positive(v12)
        val blockDeltaV = NumberInput.positive(delta)
        val settings = if (hvTempC != null && twelveVoltLow != null && blockDeltaV != null) {
            AlertSettings(hvTempC = hvTempC, twelveVoltLow = twelveVoltLow, blockDeltaV = blockDeltaV)
        } else {
            null
        }
        Button(onClick = { settings?.let(viewModel::saveAlerts) }, enabled = settings != null) { Text("Save thresholds") }
        Text("Last DTCs: ${state.lastDtcs.joinToString { it.code }.ifBlank { "none / not read yet" }}")
        if (state.dtcsIncomplete) {
            Text("The last code reply was incomplete. Codes may be missing.", color = MaterialTheme.colorScheme.error)
        }
        state.alerts.forEach { Text("${it.title}: ${it.message}") }
    }
}
