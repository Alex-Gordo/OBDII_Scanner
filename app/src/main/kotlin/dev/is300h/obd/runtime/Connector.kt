package dev.is300h.obd.runtime

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.forNewConnection
import dev.is300h.obd.ui.withoutLiveReadings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opens and closes one connection and everything that runs on it. Callers take turns. */
internal class Connector(
    private val core: RuntimeCore,
    private val parts: PollParts,
    private val terminal: TerminalControl,
    private val explorer: ExplorerControl,
) {
    private val link = core.link
    private val _state = core.state
    private val poll = PollLoop(core, parts)
    private var linkJob: Job? = null

    /** [onOpen] runs once the adapter answers, before the first reading. */
    suspend fun open(next: ObdTransport, onOpen: () -> Unit): Boolean {
        close()
        parts.engine.pedalScale.reset()
        _state.update {
            it.forNewConnection().copy(connecting = true, status = "Connecting to ${next.displayName}…")
        }
        val session = Elm327Session(next, core.scope)
        return try {
            terminal.follow(session)
            session.open()
            session.initialize()
            parts.alerts.reset()
            parts.resting.measureOnConnect(session, demo = next.kind == TransportKind.MOCK)
            // Nothing may wait from here to poll.start(), or a cancel would leave a half-open connection.
            link.transport = next
            link.session = session
            parts.trips.start()
            onOpen()
            showConnected(next.displayName)
            poll.start()
            true
        } catch (cancelled: CancellationException) {
            terminal.stop()
            // Without NonCancellable the transport would stay open and hold the adapter.
            withContext(NonCancellable) { runCatching { session.close() } }
            _state.update { it.copy(connecting = false) }
            throw cancelled
        } catch (t: Throwable) {
            terminal.stop()
            runCatching { session.close() }
            link.transport = null
            link.session = null
            _state.update { it.copy(connecting = false, connectedName = null, status = "Connect failed: ${t.message}") }
            false
        }
    }

    private fun showConnected(name: String) = _state.update {
        it.copy(
            connecting = false,
            linkLost = false,
            hadCar = true,
            connectedName = name,
            status = "Connected. Polling live data.",
            screen = if (it.profile.hybridSupported) AppScreen.OVERVIEW else AppScreen.DASHBOARD,
        )
    }

    fun watch(next: ObdTransport, onDrop: () -> Unit) {
        linkJob?.cancel()
        linkJob = core.scope.launch { next.linkDrops.collect { onDrop() } }
    }

    suspend fun close() {
        poll.stop()
        explorer.cancel()
        parts.faults.cancel()
        terminal.stop()
        linkJob?.cancel()
        linkJob = null
        parts.trips.finish()
        parts.health.stopUnfinished()
        withContext(NonCancellable) { runCatching { link.session?.close() } }
        link.session = null
        link.transport = null
        parts.log.close()
        _state.update {
            it.withoutLiveReadings().copy(connectedName = null, logging = false, status = "Disconnected")
        }
    }
}
