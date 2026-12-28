package dev.is300h.obd.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
internal fun EngineSourceControls(state: ObdUiState, viewModel: ObdViewModel, label: Color, muted: Color) {
    Note(
        if (state.engineNative) {
            "Firing-order simulation. The LFA-style V10 is the default. It is computed live and tuned to match a real LFA. It does not play a recording. Off by default."
        } else {
            "Native engine library did not load. Using the Kotlin V10 fallback. Off by default."
        },
        muted,
    )
    if (state.engineNative) {
        Text("Engine: ${state.engineName}", color = label)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { viewModel.setEngineIndex(state.engineIndex - 1) },
                modifier = Modifier.weight(1f),
            ) { Text("Previous") }
            Button(
                onClick = { viewModel.setEngineIndex(state.engineIndex + 1) },
                modifier = Modifier.weight(1f),
            ) { Text("Next") }
        }
        Note("Sound core: Meenic/firing-order, MIT, Copyright (c) 2026 Meenic.", muted)
    }
    ToggleRow("Engine sound", state.engineSound, label, viewModel::setEngineSound)
    Note("Volume", muted)
    Slider(
        value = state.engineVolume,
        onValueChange = viewModel::setEngineVolume,
        valueRange = 0f..1f,
    )
    Button(onClick = viewModel::startEngineDemoRev, modifier = Modifier.fillMaxWidth()) {
        Text(if (state.engineDemoRpm != null) "Demo rev running" else "Demo rev")
    }
}

@Composable
internal fun EngineOutputControls(state: ObdUiState, viewModel: ObdViewModel, label: Color, muted: Color) {
    val context = LocalContext.current
    Text("Output: ${state.engineOutputLabel}", color = label)
    Button(
        onClick = { viewModel.chooseEngineOutput(context) },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text("Choose output")
    }
    Note("Plays as media, so a paired Bluetooth head unit is used when it is the current output. Set the Lexus head unit to its Bluetooth audio source. The Veepeak BLE link stays up while A2DP plays.", muted)
}
