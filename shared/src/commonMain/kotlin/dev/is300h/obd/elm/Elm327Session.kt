package dev.is300h.obd.elm

import dev.is300h.obd.connection.ObdTransport
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout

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
    private val mutex = Mutex()
    private val busMutex = Mutex()
    private val rx = StringBuilder()
    private var promptWait: CompletableDeferred<String>? = null
    private var collector: Job? = null

    private val _traffic = MutableSharedFlow<TrafficLine>(extraBufferCapacity = 128)
    val traffic: SharedFlow<TrafficLine> = _traffic

    data class TrafficLine(val direction: Direction, val text: String)
    enum class Direction { TX, RX, INFO }

    suspend fun open() {
        collector?.cancel()
        collector = scope.launch {
            transport.incoming.collect { bytes ->
                val chunk = bytes.decodeToString()
                rx.append(chunk)
                if (chunk.contains('>')) {
                    val snapshot = rx.toString()
                    rx.clear()
                    promptWait?.complete(snapshot)
                }
            }
        }
        transport.connect()
        _traffic.emit(TrafficLine(Direction.INFO, "Connected to ${transport.displayName}"))
    }

    suspend fun close() {
        collector?.cancel()
        collector = null
        transport.disconnect()
        _traffic.emit(TrafficLine(Direction.INFO, "Disconnected"))
    }

    suspend fun initialize() {
        send("ATZ", timeoutMs = 8_000)
        send("ATE0")
        send("ATL0")
        send("ATS0")
        send("ATH1")
        send("ATAT1")
        send("ATCAF1")
        send("ATSP6")
        _traffic.emit(TrafficLine(Direction.INFO, "ELM327 init complete (ISO 15765-4 CAN 11/500)"))
    }

    /**
     * Send one command and wait for the prompt. [allowUnsafe] is reserved for a
     * future expert mode; the starter always enforces [SafetyFilter].
     */
    /**
     * Hold the adapter header for a whole query. Dashboard, hybrid, DTC, explorer,
     * and used-car reads share one ELM session, so ATSH must not change mid-query.
     */
    suspend fun <T> withBus(block: suspend () -> T): T = busMutex.withLock { block() }

    suspend fun send(
        command: String,
        timeoutMs: Long = 5_000,
        allowUnsafe: Boolean = false,
    ): String = mutex.withLock {
        val trimmed = command.trim()
        if (!allowUnsafe) {
            val decision = SafetyFilter.check(command)
            if (!decision.allowed) {
                val reason = decision.reason ?: "blocked"
                _traffic.emit(TrafficLine(Direction.INFO, reason))
                return@withLock reason
            }
        }
        rx.clear()
        val waiter = CompletableDeferred<String>()
        promptWait = waiter
        _traffic.emit(TrafficLine(Direction.TX, trimmed))
        transport.write((trimmed + "\r").encodeToByteArray())
        val raw = try {
            withTimeout(timeoutMs) { waiter.await() }
        } catch (t: Throwable) {
            promptWait = null
            val partial = rx.toString()
            rx.clear()
            _traffic.emit(TrafficLine(Direction.INFO, "Timeout waiting for prompt after $trimmed"))
            return@withLock partial.ifBlank { "TIMEOUT" }
        } finally {
            promptWait = null
        }
        _traffic.emit(TrafficLine(Direction.RX, raw.replace("\r", "\n").trim()))
        raw
    }

    /** Point the adapter at a physical ECU and filter replies to [responseHeader]. */
    suspend fun selectEcu(requestHeader: String, responseHeader: String) {
        val request = SafetyFilter.checkHeader(requestHeader)
        val response = SafetyFilter.checkHeader(responseHeader)
        if (!request.allowed || !response.allowed) {
            val reason = request.reason ?: response.reason ?: "CAN header rejected"
            _traffic.emit(TrafficLine(Direction.INFO, reason))
            return
        }
        val req = requestHeader.trim().replace(" ", "").uppercase()
        val rsp = responseHeader.trim().replace(" ", "").uppercase()
        send("ATSH$req")
        send("ATCRA$rsp")
        send("ATFCSH$req")
        send("ATFCSD300000")
        send("ATFCSM1")
    }

    /** Restore functional addressing used by Mode 01. */
    suspend fun restoreFunctional() {
        send("ATAR")
        send("ATSH7DF")
    }
}
