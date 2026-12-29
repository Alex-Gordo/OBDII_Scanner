package dev.is300h.obd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.is300h.obd.audio.EngineSoundPolicy

/** Passes the car's readings to the engine sound while a classic screen is open. The dial has its own feed. */
@Composable
internal fun EngineDriveFeed(state: ObdUiState, viewModel: ObdViewModel) {
    LaunchedEffect(
        state.connectedName,
        state.linkLost,
        state.live.rpm,
        state.live.speedKmh,
        state.live.throttlePct,
        state.live.acceleratorPedalPct,
        state.live.engineLoadPct,
        state.hybrid.packPowerKw,
        state.engineDemoRpm,
    ) {
        viewModel.updateEngineDrive(
            rpm = state.live.rpm?.toFloat() ?: 0f,
            // Without a speed reading from the car it stays null, so "Parked only" keeps the sound muted.
            speedKmh = state.live.speedKmh?.toFloat() ?: if (state.connectedName == null && !state.linkLost) 0f else null,
            // Before the first car the engine idles, so switching the sound on in the settings is heard at once.
            roadSpeedKmh = state.live.speedKmh?.toFloat() ?: if (state.hadCar) null else 0f,
            load = EngineSoundPolicy.load(
                state.live.throttlePct?.toFloat(),
                state.live.engineLoadPct?.toFloat(),
                state.hybrid.packPowerKw?.toFloat(),
            ),
            powerKw = state.hybrid.packPowerKw?.toFloat() ?: 0f,
        )
    }
}
