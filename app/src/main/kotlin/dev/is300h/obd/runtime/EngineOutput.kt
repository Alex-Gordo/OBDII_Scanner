package dev.is300h.obd.runtime

import android.content.Context
import dev.is300h.obd.audio.EngineSoundPlayer
import dev.is300h.obd.audio.EngineSoundPolicy
import dev.is300h.obd.audio.EngineSoundSync
import dev.is300h.obd.ui.ObdUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

internal fun latencyMs(state: ObdUiState): Float = EngineSoundSync.effectiveLatencyMs(
    auto = state.engineSyncAuto,
    measuredMs = state.engineLatencyMs,
    bluetooth = state.engineOutputBluetooth,
    manualMs = state.engineSyncMs,
    heardLaterMs = state.speakerDelay?.takeIf { state.engineOutputBluetooth && it.output == state.engineOutputLabel }?.ms,
)

/** False during a call or at zero volume. The dial then shows the real engine, not gears nobody hears. */
internal fun canBeHeard(state: ObdUiState): Boolean = !state.engineAudioPaused && state.engineVolume > 0f

/** The sound is on but silent, because the car moves and the rules say parked only. */
internal fun mutedWhileMoving(state: ObdUiState, speedKmh: Float?): Boolean =
    state.engineSound && state.engineDemoRpm == null && (speedKmh ?: 0f) > 0.5f &&
        EngineSoundPolicy.mutedWhileMoving(state.engineParkedOnly, state.engineAllowDriving)

/** The player and the one background thread that starts, stops and changes it. */
internal class EngineOutput(context: Context) {
    val player = EngineSoundPlayer(context)
    private val scope = CoroutineScope(
        SupervisorJob() + Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "engine-sound-ctl").apply { isDaemon = true }
        }.asCoroutineDispatcher(),
    )
    private var settleJob: Job? = null
    private var expireJob: Job? = null

    fun run(block: () -> Unit) {
        scope.launch { block() }
    }

    fun play(on: Boolean) = run { if (on) player.start() else player.stop() }

    fun stop() {
        cancelSettle()
        play(false)
    }

    /** Runs [expire] after [ms], unless a new reading comes first. */
    fun expireLater(ms: Long, expire: () -> Unit) {
        expireJob?.cancel()
        expireJob = scope.launch {
            delay(ms)
            expire()
        }
    }

    fun cancelExpire() {
        expireJob?.cancel()
    }

    /** Runs [sync] once more after the needle has settled. */
    fun settleLater(sync: () -> Unit) {
        settleJob?.cancel()
        settleJob = scope.launch {
            delay(420L)
            sync()
        }
    }

    fun cancelSettle() {
        settleJob?.cancel()
        settleJob = null
    }
}
