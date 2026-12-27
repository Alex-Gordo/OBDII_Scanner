package dev.is300h.obd.elm

import dev.is300h.obd.connection.ObdTransport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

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
    private val rxMutex = Mutex()
    private val rx = StringBuilder()
    private var promptWait: CompletableDeferred<String>? = null
    private var resyncWait: CompletableDeferred<Unit>? = null
    private var needsResync = false
    private var collector: Job? = null

    private val _traffic = MutableSharedFlow<TrafficLine>(extraBufferCapacity = 128)
    val traffic: SharedFlow<TrafficLine> = _traffic

    data class TrafficLine(val direction: Direction, val text: String)
    enum class Direction { TX, RX, INFO }

    suspend fun open() {
        collector?.cancel()
        // UNDISPATCHED: listen before connect() returns, or the first bytes can be lost.
        collector = scope.launch(start = CoroutineStart.UNDISPATCHED) {
            transport.incoming.collect { bytes ->
                val chunk = bytes.decodeToString()
                var snapshot: String? = null
                var resync: CompletableDeferred<Unit>? = null
                var prompt: CompletableDeferred<String>? = null
                rxMutex.withLock {
                    rx.append(chunk)
                    if (chunk.contains('>')) {
                        snapshot = rx.toString()
                        rx.clear()
                        resync = resyncWait
                        prompt = if (resync == null) promptWait else null
                    }
                }
                val ready = snapshot
                if (ready != null) {
                    if (resync != null) resync.complete(Unit)
                    else prompt?.complete(ready)
                }
            }
        }
        transport.connect()
        _traffic.emit(TrafficLine(Direction.INFO, "Connected to ${transport.displayName}"))
    }

    suspend fun close() {
        collector?.cancel()
        collector = null
        promptWait = null
        resyncWait = null
        needsResync = false
        rxMutex.withLock { rx.clear() }
        transport.disconnect()
        _traffic.emit(TrafficLine(Direction.INFO, "Disconnected"))
    }

    suspend fun initialize(atzTimeoutMs: Long = 8_000) {
        expectAdapter("ATZ", timeoutMs = atzTimeoutMs, requireElm = true)
        expectAdapter("ATE0")
        expectAdapter("ATL0")
        expectAdapter("ATS0")
        expectAdapter("ATH1")
        expectAdapter("ATAT1")
        expectAdapter("ATCAF1")
        expectAdapter("ATSP6")
        _traffic.emit(TrafficLine(Direction.INFO, "ELM327 init complete (ISO 15765-4 CAN 11/500)"))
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
        if (needsResync) resyncLocked()
        val waiter = CompletableDeferred<String>()
        rxMutex.withLock {
            rx.clear()
            promptWait = waiter
        }
        _traffic.emit(TrafficLine(Direction.TX, trimmed))
        try {
            transport.write((trimmed + "\r").encodeToByteArray())
        } catch (t: Throwable) {
            // The adapter may still have received the command and answer it late.
            promptWait = null
            needsResync = true
            throw t
        }
        val raw = try {
            withTimeout(timeoutMs) { waiter.await() }
        } catch (timeout: TimeoutCancellationException) {
            promptWait = null
            needsResync = true
            val partial = rxMutex.withLock { rx.toString() }
            _traffic.emit(TrafficLine(Direction.INFO, "Timeout waiting for prompt after $trimmed"))
            // Leave the partial buffer in place. The next send waits for the late
            // prompt, or sends CR, so that reply cannot be read as the next answer.
            return@withLock partial.ifBlank { "TIMEOUT" }
        } catch (cancelled: CancellationException) {
            promptWait = null
            needsResync = true
            throw cancelled
        } finally {
            if (promptWait === waiter) promptWait = null
        }
        _traffic.emit(TrafficLine(Direction.RX, raw.replace("\r", "\n").trim()))
        raw
    }

    /**
     * Send a command typed by the user. ATZ also resets the setup from
     * [initialize], and every parser depends on it, so it is applied again.
     */
    suspend fun sendTyped(command: String, timeoutMs: Long = 8_000): String = withBus {
        val raw = send(command, timeoutMs = timeoutMs)
        if (command.replace(" ", "").equals("ATZ", ignoreCase = true)) initialize()
        raw
    }

    /**
     * Point the adapter at a physical ECU and filter replies to [responseHeader].
     * Throws when a header is not allowed: the caller's next request would
     * otherwise go to whichever ECU was selected before.
     */
    suspend fun selectEcu(requestHeader: String, responseHeader: String) {
        val request = SafetyFilter.checkHeader(requestHeader)
        val response = SafetyFilter.checkHeader(responseHeader)
        if (!request.allowed || !response.allowed) {
            val reason = request.reason ?: response.reason ?: "CAN header rejected"
            _traffic.emit(TrafficLine(Direction.INFO, reason))
            throw IllegalArgumentException(reason)
        }
        val req = requestHeader.trim().replace(" ", "").uppercase()
        val rsp = responseHeader.trim().replace(" ", "").uppercase()
        send("ATSH$req")
        send("ATCRA$rsp")
        send("ATFCSH$req")
        send("ATFCSD300000")
        send("ATFCSM1")
    }

    /**
     * Restore functional addressing used by Mode 01. ATFCSM0 returns flow control
     * to automatic; otherwise multi-frame replies from other ECUs stop after the
     * first frame, because the "continue" still goes to the last selected ECU.
     */
    suspend fun restoreFunctional() {
        send("ATFCSM0")
        send("ATAR")
        send("ATSH7DF")
    }

    private suspend fun expectAdapter(command: String, timeoutMs: Long = 5_000, requireElm: Boolean = false) {
        val raw = send(command, timeoutMs = timeoutMs)
        val upper = raw.uppercase()
        val dead = raw.isBlank() ||
            raw.contains("TIMEOUT") ||
            ElmText.isNoData(raw) ||
            upper.contains("UNABLE TO CONNECT") ||
            upper.trim() == "?" ||
            upper.contains("ERROR")
        val identified = upper.contains("ELM") || upper.contains("OBD") || upper.contains("OK")
        val accepted = if (requireElm) {
            upper.contains("ELM") || upper.contains("OBD")
        } else {
            upper.contains("OK") || identified
        }
        if (dead || !accepted) {
            throw IllegalStateException("Adapter did not answer $command")
        }
    }

    /**
     * Drop a late reply before the next command. Wait briefly for a prompt that
     * is already on the way, otherwise send CR and wait for the adapter prompt.
     */
    private suspend fun resyncLocked() {
        val waiter = CompletableDeferred<Unit>()
        rxMutex.withLock { resyncWait = waiter }
        try {
            val already = withTimeoutOrNull(250) { waiter.await() }
            if (already == null) {
                transport.write("\r".encodeToByteArray())
                withTimeoutOrNull(1_500) { waiter.await() }
            }
            // Only here: after a failed write or a cancel, the next send must try again.
            needsResync = false
        } finally {
            resyncWait = null
            rxMutex.withLock { rx.clear() }
        }
    }
}
