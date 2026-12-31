package dev.is300h.obd.runtime

import dev.is300h.obd.connection.DEMO_CODES
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.ReplayTransport
import dev.is300h.obd.connection.TransportFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Connects, disconnects and reconnects. Only one attempt runs at a time. */
internal class ConnectionControl(
    private val core: RuntimeCore,
    private val connector: Connector,
    transports: TransportFactory,
) {
    private val scope = core.scope
    private val store = core.store
    private val _state = core.state
    private val saved = SavedAdapter(store, transports)
    val reconnect = Reconnect(core, saved, { connector.carTest.needsLink }) { next -> connectNow(next, persist = true) }
    private val mutex = Mutex()
    private var connectJob: Job? = null

    fun connectMock() = play(MockObdTransport(_state.value.profile, DEMO_CODES))

    /** Connects to a car that is not there: the demo, or a recorded drive. */
    fun play(next: ObdTransport) {
        connector.carTest.finish()
        reconnect.wanted = false
        launchConnect(next, persist = false)
    }

    /** False when this phone cannot reach the adapter. Otherwise [prepare] runs before the old connection closes. */
    fun connectDevice(device: DiscoveredDevice, address: String, prepare: () -> Unit): Boolean {
        val next = saved.transportFor(device, address) ?: return false
        saved.save(device)
        prepare()
        connector.carTest.finish()
        launchConnect(next, persist = true)
        return true
    }

    /**
     * Connect to the saved adapter unless a connection is up or on its way.
     *
     * The foreground service and the Bluetooth broadcast call this, often because
     * of a connection this class is already making. A second one would drop it.
     */
    fun connectIfIdle() {
        if (core.link.session != null || _state.value.connecting || connectJob?.isActive == true) return
        saved.transport()?.let { launchConnect(it, persist = true) }
    }

    /** Replace whatever connection attempt is running with this one. */
    private fun launchConnect(next: ObdTransport, persist: Boolean) {
        reconnect.cancel()
        connectJob?.cancel()
        connectJob = scope.launch {
            // reconnect.wanted stays true from an earlier session that lost its link.
            if (!connectNow(next, persist)) reconnect.startIfWanted()
        }
    }

    private suspend fun connectNow(next: ObdTransport, persist: Boolean): Boolean = mutex.withLock {
        connector.open(next) {
            reconnect.wanted = persist
            if (persist) core.keeper.begin() else core.keeper.end()
            connector.watch.start(next) { handleLinkDrop(next) }
        }.also { open -> if (open && persist) core.keeper.linkBack() }
    }

    fun disconnect() {
        connector.carTest.finish()
        reconnect.wanted = false
        reconnect.cancel()
        connectJob?.cancel()
        connectJob = null
        core.keeper.end()
        scope.launch {
            mutex.withLock {
                connector.close()
                _state.update { it.copy(linkLost = false) }
            }
        }
    }

    private fun handleLinkDrop(dropped: ObdTransport) {
        scope.launch {
            mutex.withLock {
                // The user may have connected to something else while this waited.
                if (core.link.transport !== dropped) return@launch
                core.keeper.linkLost()
                connector.close()
                val over = dropped is ReplayTransport
                _state.update { it.copy(status = if (over) "The replay is over" else "Adapter link lost", linkLost = !over) }
            }
            reconnect.startIfWanted()
        }
    }
}
