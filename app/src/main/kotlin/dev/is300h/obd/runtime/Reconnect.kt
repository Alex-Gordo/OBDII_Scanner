package dev.is300h.obd.runtime

import dev.is300h.obd.connection.ObdTransport
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Tries the saved adapter again after a lost link, with a growing pause. */
internal class Reconnect(
    private val core: RuntimeCore,
    private val saved: SavedAdapter,
    private val recording: () -> Boolean,
    private val connect: suspend (ObdTransport) -> Boolean,
) {
    private val store = core.store
    private val keeper = core.keeper
    private var job: Job? = null

    /** Stays true after a lost link, so a failed attempt goes on trying. */
    @Volatile var wanted = false

    /** Nobody may have to touch the phone during a drive or a car test. Only auto-start goes on after that. */
    private val allowed: Boolean get() = wanted && (store.autoStart || keeper.waitsForLink || recording())

    fun startIfWanted() {
        if (job?.isActive == true) return
        if (!allowed) return letGo()
        job = core.scope.launch {
            core.state.update { it.copy(reconnecting = true, driveMayGoOn = keeper.waitsForLink) }
            try {
                tryAgain()
            } finally {
                core.state.update { it.copy(reconnecting = false, driveMayGoOn = false) }
            }
            if (core.link.session != null) return@launch
            letGo()
            core.state.update { it.copy(status = "The adapter did not come back. Connect again to go on.") }
        }
    }

    private suspend fun tryAgain() {
        var waitMs = 1_000L
        while (allowed && core.link.session == null) {
            core.state.update { it.copy(status = "Adapter link lost. Reconnecting in ${waitMs / 1000}s…") }
            delay(waitMs)
            // The drive is over. Auto-start goes on trying, but no longer keeps the phone awake for it.
            if (!keeper.waitsForLink) letGo()
            if (!allowed || core.link.session != null) return
            val next = saved.transport() ?: return
            // The link can drop again before this attempt ends. Then there is no session, and nobody else retries.
            if (connect(next) && core.link.session != null) return
            waitMs = (waitMs * 2).coerceAtMost(30_000L)
        }
    }

    /** Nothing waits for the adapter any more, except perhaps a recording. */
    private fun letGo() {
        if (keeper.active) keeper.end(keepService = recording())
        core.state.update { it.copy(driveMayGoOn = false) }
    }

    fun cancel() {
        job?.cancel()
        job = null
    }

    fun setAutoStart(enabled: Boolean) {
        store.autoStart = enabled
        core.state.update { it.copy(autoStart = enabled) }
        // During a recording the link may be lost right now, and it has to come back.
        if (recording()) return
        val connected = core.link.session != null && !core.link.isDemo
        wanted = connected || (enabled && wanted)
        // A trip with a connected adapter is kept with or without auto-start.
        if (!wanted) {
            if (core.state.value.reconnecting) core.state.update { it.copy(status = "Adapter link lost") }
            cancel()
            if (!enabled) keeper.end()
        }
    }
}
