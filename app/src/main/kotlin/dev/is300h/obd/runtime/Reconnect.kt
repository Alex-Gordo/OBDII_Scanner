package dev.is300h.obd.runtime

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.service.ObdForegroundService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Tries the saved adapter again after a lost link, with a growing pause. */
internal class Reconnect(
    private val core: RuntimeCore,
    private val saved: SavedAdapter,
    private val connect: suspend (ObdTransport) -> Boolean,
) {
    private val store = core.store
    private var job: Job? = null

    /** Stays true after a lost link, so a failed attempt goes on trying. */
    @Volatile var wanted = false

    fun startIfWanted() {
        if (!wanted || !store.autoStart || job?.isActive == true) return
        job = core.scope.launch {
            var waitMs = 1_000L
            while (isActive && wanted && store.autoStart && core.link.session == null) {
                core.state.update { it.copy(status = "Adapter link lost. Reconnecting in ${waitMs / 1000}s…") }
                delay(waitMs)
                if (!wanted || !store.autoStart || core.link.session != null) return@launch
                val next = saved.transport() ?: return@launch
                // The link can drop again before this attempt ends. Then there is no session, and nobody else retries.
                if (connect(next) && core.link.session != null) return@launch
                waitMs = (waitMs * 2).coerceAtMost(30_000L)
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }

    fun setAutoStart(enabled: Boolean) {
        store.autoStart = enabled
        wanted = enabled && core.link.session != null && !core.link.isDemo
        if (!enabled) {
            cancel()
            ObdForegroundService.stop(core.context)
        } else if (wanted) {
            ObdForegroundService.start(core.context)
        }
        core.state.update { it.copy(autoStart = enabled) }
    }
}
