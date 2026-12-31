package dev.is300h.obd.elm

import dev.is300h.obd.connection.ObdTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * ELM327 session: one command at a time, wait for the '>' prompt, apply timeouts.
 *
 * Init sequence used by this starter:
 *   ATZ, ATE0, ATL0, ATS0, ATH1, ATAT1, ATCAF1, ATSP6
 *
 * ATH1 keeps CAN IDs visible so hybrid replies (7EA / 7DA / 74F) can be filtered.
 * ATSP6 selects ISO 15765-4 CAN 11-bit 500 kbit/s, which both Lexus hybrids use.
 */
class Elm327Session(
    private val transport: ObdTransport,
    private val scope: CoroutineScope,
) {
    private val link = ElmLink(transport)
    private val busMutex = Mutex()
    private var collector: Job? = null

    val traffic: SharedFlow<TrafficLine> = link.traffic

    data class TrafficLine(val direction: Direction, val text: String)
    enum class Direction { TX, RX, INFO }

    suspend fun open() {
        collector?.cancel()
        // UNDISPATCHED: listen before connect() returns, or the first bytes can be lost.
        collector = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            transport.incoming.collect { bytes -> link.receive(bytes) }
        }
        transport.connect()
        link.note("Connected to ${transport.displayName}")
    }

    suspend fun close() {
        collector?.cancel()
        collector = null
        link.reset()
        transport.disconnect()
        link.note("Disconnected")
    }

    suspend fun initialize(atzTimeoutMs: Long = 8_000) {
        runSetup(atzTimeoutMs)
        link.note("ELM327 init complete (ISO 15765-4 CAN 11/500)")
    }

    /**
     * Hold the adapter header for a whole query. Dashboard, hybrid, DTC, explorer,
     * and used-car reads share one ELM session, so ATSH must not change mid-query.
     */
    suspend fun <T> withBus(block: suspend () -> T): T = busMutex.withLock { block() }

    /**
     * Send one command and wait for the prompt. [allowUnsafe] is reserved for a
     * future expert mode; the starter always enforces [SafetyFilter].
     */
    suspend fun send(command: String, timeoutMs: Long = 5_000, allowUnsafe: Boolean = false): String = link.exchange(command.trim(), timeoutMs) {
        val decision = SafetyFilter.check(command)
        if (allowUnsafe || decision.allowed) null else decision.reason ?: "blocked"
    }

    /**
     * Send a command typed by the user. ATZ also resets the setup from
     * [initialize], and every parser depends on it, so it is applied again.
     */
    suspend fun sendTyped(command: String, timeoutMs: Long = 8_000): String = withBus {
        send(command, timeoutMs).also { if (command.replace(" ", "").equals("ATZ", ignoreCase = true)) initialize() }
    }

    /**
     * Point the adapter at a physical ECU and filter replies to [responseHeader].
     * Throws when a header is not allowed: the caller's next request would
     * otherwise go to whichever ECU was selected before.
     */
    suspend fun selectEcu(requestHeader: String, responseHeader: String) {
        val refusal = headerRefusal(requestHeader) ?: headerRefusal(responseHeader)
        if (refusal != null) {
            link.note(refusal)
            throw IllegalArgumentException(refusal)
        }
        selectCommands(requestHeader, responseHeader).forEach { send(it) }
        // Still in place when the last selected ECU was another one, without a way back to all ECUs in between.
        if (!link.ownFlow) link.ownFlow = OWN_FLOW_COMMANDS.map { send(it) }.all { it.contains("OK") }
    }

    /** Restore functional addressing used by Mode 01. Sends nothing when it is still in place. */
    suspend fun restoreFunctional() {
        if (link.functional) return
        link.functional = FUNCTIONAL_COMMANDS.map { send(it) }.all { it.contains("OK") }
    }
}
