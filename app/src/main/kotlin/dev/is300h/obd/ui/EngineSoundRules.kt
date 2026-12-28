package dev.is300h.obd.ui

import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.is300h.obd.audio.EngineSoundSync
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Muted
import kotlin.math.roundToInt

@Composable
internal fun EngineSyncControls(state: ObdUiState, viewModel: ObdViewModel) {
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
    Hint(latencyText)
    SwitchRow("Auto sync", state.engineSyncAuto, viewModel::setEngineSyncAuto)
    Hint("Sync lead ${syncMs.roundToInt()} ms. Auto leads the sound by the measured latency so Bluetooth speakers line up with the tach. Move the slider to set the lead yourself.")
    Slider(
        value = if (state.engineSyncAuto) syncMs else state.engineSyncMs,
        onValueChange = viewModel::setEngineSyncMs,
        valueRange = 0f..EngineSoundSync.MAX_LATENCY_MS,
    )
}

@Composable
internal fun EnginePlayRules(state: ObdUiState, viewModel: ObdViewModel) {
    SwitchRow("Parked only", state.engineParkedOnly, viewModel::setEngineParkedOnly)
    Hint("Parked only mutes the sound whenever speed is above zero. Turning this off also turns on Play while driving.")
    SwitchRow("Play while driving", state.engineAllowDriving, viewModel::setEngineAllowDriving)
    Hint("Play while driving keeps the sound audible while moving and turns Parked only off. Leave both at the default mute-while-moving pair unless a passenger is not relying on you to watch the road.")
    SwitchRow("Simulated gears", state.engineGears, viewModel::setEngineGears)
    Hint("Six virtual gears follow road speed and the pedal, so the sound shifts up and down and also plays in EV. While you hear them, the needle and the gear number on the dial show the simulated engine, not the real one. Turn this off to follow real engine RPM and stay silent in EV.")
    if (state.engineSoundMutedMoving) {
        Text("Muted while moving. Turn on Play while driving to hear it on the road.", color = Muted)
    }
}
