package dev.is300h.obd.runtime

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.ReplayTransport
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.ui.forNewConnection
import dev.is300h.obd.ui.homeScreen
import dev.is300h.obd.ui.withoutLiveReadings
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.update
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
    val watch = LinkWatch(core.scope)
    val carTest = parts.carTest

    /** [onOpen] runs once the adapter answers, before the first reading. */
    suspend fun open(next: ObdTransport, onOpen: () -> Unit): Boolean {
        close()
        parts.engine.pedalScale.reset()
        _state.update {
            it.forNewConnection().copy(profile = (next as? ReplayTransport)?.profile ?: it.profile, connecting = true, status = "Connecting to ${next.displayName}…")
        }
        val session = Elm327Session(next, core.scope)
        return try {
            terminal.follow(session)
            session.open()
            session.initialize()
            // First, so a link that drops during the measurement is noticed too.
            onOpen()
            parts.alerts.reset()
            parts.resting.measureOnConnect(session, demo = next.kind == TransportKind.MOCK)
            // Nothing may wait from here to poll.start(), or a cancel would leave a half-open connection.
            link.transport = next
            link.session = session
            parts.trips.start()
            showConnected(next)
            poll.start()
            carTest.resume()
            true
        } catch (cancelled: CancellationException) {
            terminal.stop()
            watch.stop()
            // Without NonCancellable the transport would stay open and hold the adapter.
            withContext(NonCancellable) { runCatching { session.close() } }
            _state.update { it.copy(connecting = false) }
            throw cancelled
        } catch (t: Throwable) {
            terminal.stop()
            watch.stop()
            runCatching { session.close() }
            link.transport = null
            link.session = null
            _state.update { it.copy(connecting = false, connectedName = null, status = "Connect failed: ${t.message}") }
            false
        }
    }

    private fun showConnected(next: ObdTransport) = _state.update {
        it.copy(
            connecting = false,
            linkLost = false,
            hadCar = true,
            connectedName = next.displayName,
            replay = next is ReplayTransport,
            status = "Connected. Polling live data.",
            screen = if (carTest.runs) it.screen else it.homeScreen(),
        )
    }

    suspend fun close() {
        poll.stop()
        explorer.cancel()
        parts.faults.cancel()
        parts.selfTests.cancel()
        carTest.pause()
        parts.reports.cancel()
        terminal.stop()
        watch.stop()
        parts.trips.finish()
        parts.health.stopUnfinished()
        withContext(NonCancellable) { runCatching { link.session?.close() } }
        link.session = null
        link.transport = null
        parts.log.close()
        _state.update {
            it.withoutLiveReadings().copy(profile = VehicleProfiles.byId(core.store.profileId), connectedName = null, replay = false, logging = false, status = "Disconnected")
        }
    }
}
