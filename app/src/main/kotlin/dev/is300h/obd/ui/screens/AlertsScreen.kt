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
import dev.is300h.obd.lfa.AlertList
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.ui.NumberField
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.liveAlerts

/** What needs attention, the same list as beside the dial, and the limits from which the app warns. */
@Composable
internal fun AlertsScreen(state: ObdUiState, viewModel: ObdViewModel, onFaults: () -> Unit) = Page {
    AlertList(liveAlerts(state))
    if (state.checks.lightOn == true) DialButton("Why is the light on?", onFaults, Modifier.fillMaxWidth(), icon = LfaIcon.ENGINE)
    Hint("Last trouble codes: ${state.lastDtcs.joinToString { it.code }.ifBlank { "none / not read yet" }}")
    if (state.dtcsIncomplete) Text("The last code reply was incomplete. Codes may be missing.", color = MaterialTheme.colorScheme.error)
    SectionTitle("Warn me from")
    Thresholds(state, viewModel)
    Hint("New trouble codes are reported, never cleared. The hybrid readings are community-sourced.")
}

@Composable
private fun Thresholds(state: ObdUiState, viewModel: ObdViewModel) = PanelCard {
    var hv by rememberSaveable { mutableStateOf(state.alertSettings.hvTempC.toString()) }
    var v12 by rememberSaveable { mutableStateOf(state.alertSettings.twelveVoltLow.toString()) }
    var delta by rememberSaveable { mutableStateOf(state.alertSettings.blockDeltaV.toString()) }
    NumberField(hv, { hv = it }, "Hybrid battery temperature, °C")
    NumberField(v12, { v12 = it }, "12 V battery, volts")
    NumberField(delta, { delta = it }, "Difference between battery blocks, volts")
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
