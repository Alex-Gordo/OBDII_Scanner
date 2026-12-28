package dev.is300h.obd.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.kit.DialButton

@Composable
internal fun EngineSourceControls(state: ObdUiState, viewModel: ObdViewModel) {
    Hint(
        if (state.engineNative) {
            "Firing-order simulation. The LFA-style V10 is the default. It is computed live and tuned to match a real LFA. It does not play a recording. Off by default."
        } else {
            "Native engine library did not load. Using the Kotlin V10 fallback. Off by default."
        },
    )
    if (state.engineNative) {
        Text("Engine: ${state.engineName}")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DialButton("Previous", { viewModel.setEngineIndex(state.engineIndex - 1) }, Modifier.weight(1f))
            DialButton("Next", { viewModel.setEngineIndex(state.engineIndex + 1) }, Modifier.weight(1f))
        }
        Hint("Sound core: Meenic/firing-order, MIT, Copyright (c) 2026 Meenic.")
    }
    SwitchRow("Engine sound", state.engineSound, viewModel::setEngineSound)
    Hint("Volume")
    Slider(
        value = state.engineVolume,
        onValueChange = viewModel::setEngineVolume,
        valueRange = 0f..1f,
    )
    DialButton(if (state.engineDemoRpm != null) "Demo rev running" else "Demo rev", viewModel::startEngineDemoRev, Modifier.fillMaxWidth())
}

@Composable
internal fun EngineOutputControls(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Text("Output: ${state.engineOutputLabel}")
    DialButton("Choose output", { viewModel.chooseEngineOutput(context) }, Modifier.fillMaxWidth())
    Hint("Plays as media, so a paired Bluetooth head unit is used when it is the current output. Set the Lexus head unit to its Bluetooth audio source. The Veepeak BLE link stays up while A2DP plays.")
}
