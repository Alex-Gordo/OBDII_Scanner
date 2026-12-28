package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.elm.NumberInput
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.ui.NumberField
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.Verdict

/** What needs attention now, and the limits from which the app warns. */
@Composable
internal fun AlertsScreen(state: ObdUiState, viewModel: ObdViewModel) = Page {
    val codes = state.lastDtcs.joinToString { it.code }.ifBlank { "none / not read yet" }
    if (state.alerts.isEmpty()) {
        Verdict(LfaIcon.ALERT, Muted, "No alerts now", "Last DTCs: $codes")
    } else {
        state.alerts.forEach { Verdict(LfaIcon.ALERT, Amber, it.title, it.message) }
        Hint("Last DTCs: $codes")
    }
    if (state.dtcsIncomplete) Text("The last code reply was incomplete. Codes may be missing.", color = MaterialTheme.colorScheme.error)
    SectionTitle("Warn me from")
    Thresholds(state, viewModel)
    Hint("New DTCs are reported, never cleared. Hybrid thresholds use community PIDs.")
}

@Composable
private fun Thresholds(state: ObdUiState, viewModel: ObdViewModel) = PanelCard {
    var hv by rememberSaveable { mutableStateOf(state.alertSettings.hvTempC.toString()) }
    var v12 by rememberSaveable { mutableStateOf(state.alertSettings.twelveVoltLow.toString()) }
    var delta by rememberSaveable { mutableStateOf(state.alertSettings.blockDeltaV.toString()) }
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
    DialButton("Save thresholds", { settings?.let(viewModel::saveAlerts) }, Modifier.fillMaxWidth(), enabled = settings != null, main = true)
}
