package dev.is300h.obd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.EngineSoundSync
import kotlin.math.roundToInt

@Composable
fun EngineSoundPanel(
    state: ObdUiState,
    viewModel: ObdViewModel,
    dark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val label = if (dark) Color(0xFFE6EDF2) else MaterialTheme.colorScheme.onSurface
    val muted = if (dark) Color(0xFF9AA7B2) else MaterialTheme.colorScheme.onSurfaceVariant
    val context = LocalContext.current
    val syncMs = EngineSoundSync.effectiveLatencyMs(
        auto = state.engineSyncAuto,
        measuredMs = state.engineLatencyMs,
        bluetooth = state.engineOutputBluetooth,
        manualMs = state.engineSyncMs,
    )
    Column(
        modifier
            .fillMaxWidth()
            .then(if (dark) Modifier.heightIn(max = 280.dp) else Modifier)
            .verticalScroll(rememberScrollState())
            .then(if (dark) Modifier.background(Color(0xE6080B10)).padding(12.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Engine sound", color = label, style = MaterialTheme.typography.titleSmall)
        Text(
            if (state.engineNative) {
                "Firing-order simulation that follows engine RPM. Exotic V10 is the default. Off by default. Silent in EV unless virtual engine is on. Not a recording of the LFA."
            } else {
                "Native engine library did not load. Using the Kotlin V10 fallback. Off by default. Silent in EV unless virtual engine is on."
            },
            color = muted,
            style = MaterialTheme.typography.bodySmall,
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
            Text(
                "Sound core: Meenic/firing-order, MIT, Copyright (c) 2026 Meenic.",
                color = muted,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        ToggleRow("Engine sound", state.engineSound, label, viewModel::setEngineSound)
        Text("Volume", color = muted, style = MaterialTheme.typography.bodySmall)
        Slider(
            value = state.engineVolume,
            onValueChange = viewModel::setEngineVolume,
            valueRange = 0f..1f,
        )
        Button(onClick = viewModel::startEngineDemoRev, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.engineDemoRpm != null) "Demo rev running" else "Demo rev")
        }
        Text("Output: ${state.engineOutputLabel}", color = label)
        Button(
            onClick = { viewModel.chooseEngineOutput(context) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Choose output")
        }
        Text(
            "Plays as media, so a paired Bluetooth head unit is used when it is the current output. Set the Lexus head unit to its Bluetooth audio source. The Veepeak BLE link stays up while A2DP plays.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        val latencyText = if (state.engineLatencyMs > 0f) {
            "Measured output latency: ${state.engineLatencyMs.roundToInt()} ms"
        } else {
            "Measured output latency: play the sound to read it"
        }
        Text(latencyText, color = muted, style = MaterialTheme.typography.bodySmall)
        ToggleRow("Auto sync", state.engineSyncAuto, label, viewModel::setEngineSyncAuto)
        Text(
            "Sync lead ${syncMs.roundToInt()} ms. Auto leads the sound by the measured latency so Bluetooth speakers line up with the tach. Move the slider to set the lead yourself.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        Slider(
            value = if (state.engineSyncAuto) syncMs else state.engineSyncMs,
            onValueChange = viewModel::setEngineSyncMs,
            valueRange = 0f..EngineSoundSync.MAX_LATENCY_MS,
        )
        if (state.engineAudioPaused) {
            Text("Paused for a call or another audio prompt.", color = muted)
        } else if (state.engineAudioDucked) {
            Text("Ducked for a navigation prompt.", color = muted)
        }
        ToggleRow("Parked only", state.engineParkedOnly, label, viewModel::setEngineParkedOnly)
        Text(
            "Parked only mutes the sound whenever speed is above zero. Turning this off also turns on Play while driving.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToggleRow("Play while driving", state.engineAllowDriving, label, viewModel::setEngineAllowDriving)
        Text(
            "Play while driving keeps the sound audible while moving and turns Parked only off. Leave both at the default mute-while-moving pair unless a passenger is not relying on you to watch the road.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToggleRow("Virtual engine", state.engineVirtual, label, viewModel::setEngineVirtual)
        Text(
            "When the real engine is off, map speed and pack power to a synthetic RPM. Leave this off to stay silent in EV.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        if (state.engineSoundMutedMoving) {
            Text("Muted while moving. Turn on Play while driving to hear it on the road.", color = muted)
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = color, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
