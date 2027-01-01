package dev.is300h.obd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import dev.is300h.obd.audio.EngineSoundPolicy
import dev.is300h.obd.lfa.ClusterReading

/** Keeps the simulated engine in step with whatever the dial shows. */
@Composable
internal fun EngineSoundFeed(reading: ClusterReading, state: ObdUiState, viewModel: ObdViewModel) {
    val speed = engineSpeed(state)
    LaunchedEffect(
        state.connectedName,
        state.linkLost,
        reading.rpm,
        reading.speedKmh,
        reading.packKw,
        state.engineDemoRpm,
        state.live.throttlePct,
        state.live.acceleratorPedalPct,
        state.live.engineLoadPct,
        speed,
    ) {
        viewModel.updateEngineDrive(
            rpm = reading.rpm,
            speedKmh = speed,
            roadSpeedKmh = if (reading.demo) reading.speedKmh else state.live.speedKmh?.toFloat(),
            load = EngineSoundPolicy.load(
                state.live.throttlePct?.toFloat(),
                state.live.engineLoadPct?.toFloat(),
                reading.packKw,
            ),
            powerKw = reading.packKw ?: 0f,
        )
    }
}

/**
 * Real speed for the "Play while driving" switch. Without any car the phone counts as parked. After a lost
 * link the speed is unknown, and unknown keeps the sound muted.
 */
internal fun engineSpeed(state: ObdUiState): Float? = when {
    state.connectedName != null -> state.live.speedKmh?.toFloat()
    state.linkLost -> null
    else -> 0f
}
