package dev.is300h.obd.ui

import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import dev.is300h.obd.audio.EngineSoundSync
import kotlin.math.roundToInt

@Composable
internal fun EngineSyncControls(state: ObdUiState, viewModel: ObdViewModel, label: Color, muted: Color) {
    val syncMs = EngineSoundSync.effectiveLatencyMs(
        auto = state.engineSyncAuto,
        measuredMs = state.engineLatencyMs,
        bluetooth = state.engineOutputBluetooth,
        manualMs = state.engineSyncMs,
    )
    val latencyText = if (state.engineLatencyMs > 0f) {
        "Measured output latency: ${state.engineLatencyMs.roundToInt()} ms"
    } else {
        "Measured output latency: play the sound to read it"
    }
    Note(latencyText, muted)
    ToggleRow("Auto sync", state.engineSyncAuto, label, viewModel::setEngineSyncAuto)
    Note("Sync lead ${syncMs.roundToInt()} ms. Auto leads the sound by the measured latency so Bluetooth speakers line up with the tach. Move the slider to set the lead yourself.", muted)
    Slider(
        value = if (state.engineSyncAuto) syncMs else state.engineSyncMs,
        onValueChange = viewModel::setEngineSyncMs,
        valueRange = 0f..EngineSoundSync.MAX_LATENCY_MS,
    )
}

@Composable
internal fun EnginePlayRules(state: ObdUiState, viewModel: ObdViewModel, label: Color, muted: Color) {
    ToggleRow("Parked only", state.engineParkedOnly, label, viewModel::setEngineParkedOnly)
    Note("Parked only mutes the sound whenever speed is above zero. Turning this off also turns on Play while driving.", muted)
    ToggleRow("Play while driving", state.engineAllowDriving, label, viewModel::setEngineAllowDriving)
    Note("Play while driving keeps the sound audible while moving and turns Parked only off. Leave both at the default mute-while-moving pair unless a passenger is not relying on you to watch the road.", muted)
    ToggleRow("Simulated gears", state.engineGears, label, viewModel::setEngineGears)
    Note("Six virtual gears follow road speed and the pedal, so the sound shifts up and down and also plays in EV. While you hear them, the needle and the gear number on the dial show the simulated engine, not the real one. Turn this off to follow real engine RPM and stay silent in EV.", muted)
    if (state.engineSoundMutedMoving) {
        Text("Muted while moving. Turn on Play while driving to hear it on the road.", color = muted)
    }
}
