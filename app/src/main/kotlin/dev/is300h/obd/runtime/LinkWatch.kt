package dev.is300h.obd.runtime

import dev.is300h.obd.connection.ObdTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Listens for the loss of one adapter link at a time. */
internal class LinkWatch(private val scope: CoroutineScope) {
    private var job: Job? = null

    fun start(next: ObdTransport, onDrop: () -> Unit) {
        stop()
        // Undispatched, because a drop before the collector runs would be lost.
        job = scope.launch(start = CoroutineStart.UNDISPATCHED) { next.linkDrops.collect { onDrop() } }
    }

    fun stop() {
        job?.cancel()
        job = null
    }
}
