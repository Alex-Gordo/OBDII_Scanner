package dev.is300h.obd.elm

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session.Direction
import dev.is300h.obd.elm.Elm327Session.TrafficLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

/** Sends one command at a time and pairs it with its own reply, also after a timeout or a failed write. */
internal class ElmLink(private val transport: ObdTransport) {
    private val mutex = Mutex()
    private val buffer = ReplyBuffer()
    private var needsResync = false

    /** True while the adapter is known to ask every ECU. Any doubt clears it. */
    var functional = false

    /** True while the adapter is known to use the flow control of [selectCommands]. Any doubt clears it. */
    var ownFlow = false

    private val _traffic = MutableSharedFlow<TrafficLine>(extraBufferCapacity = 128)
    val traffic: SharedFlow<TrafficLine> = _traffic

    suspend fun receive(bytes: ByteArray) = buffer.receive(bytes)

    suspend fun note(text: String) = _traffic.emit(TrafficLine(Direction.INFO, text))

    suspend fun reset() {
        functional = false
        ownFlow = false
        needsResync = false
        buffer.reset()
    }

    /** [refusal] runs under the lock, so a refused command keeps its place in the queue. */
    suspend fun exchange(command: String, timeoutMs: Long, refusal: () -> String?): String = mutex.withLock {
        refusal()?.let { reason ->
            note(reason)
            return@withLock reason
        }
        val wasFunctional = functional
        functional = false
        val hadOwnFlow = ownFlow
        ownFlow = false
        if (needsResync) resync()
        val waiter = buffer.expectReply()
        _traffic.emit(TrafficLine(Direction.TX, command))
        try {
            transport.write((command + "\r").encodeToByteArray())
        } catch (t: Throwable) {
            // The adapter may still have received the command and answer it late.
            buffer.forgetReply()
            needsResync = true
            throw t
        }
        val raw = try {
            withTimeout(timeoutMs) { waiter.await() }
        } catch (timeout: TimeoutCancellationException) {
            needsResync = true
            buffer.forgetReply()
            val partial = buffer.partial()
            note("Timeout waiting for prompt after $command")
            // Leave the partial buffer in place. The next send waits for the late
            // prompt, or sends CR, so that reply cannot be read as the next answer.
            return@withLock partial.ifBlank { "TIMEOUT" }
        } catch (cancelled: CancellationException) {
            needsResync = true
            throw cancelled
        } finally {
            // The lock is held, so nobody else is waiting for a reply.
            buffer.forgetReply()
        }
        // A start-up banner in the reply means the adapter restarted and lost its setup.
        // ATRV only reads the voltage. Any other adapter command may have changed the setup.
        val setupKept = !command.startsWith("AT", ignoreCase = true) || command.equals("ATRV", ignoreCase = true)
        functional = wasFunctional && setupKept && !raw.contains("ELM")
        ownFlow = hadOwnFlow && keepsFlow(command) && !raw.contains("ELM")
        _traffic.emit(TrafficLine(Direction.RX, raw.replace("\r", "\n").trim()))
        raw
    }

    /**
     * Drop a late reply before the next command. Wait briefly for a prompt that
     * is already on the way, otherwise send CR and wait for the adapter prompt.
     */
    private suspend fun resync() {
        val waiter = buffer.expectLatePrompt()
        try {
            val already = withTimeoutOrNull(250) { waiter.await() }
            if (already == null) {
                transport.write("\r".encodeToByteArray())
                withTimeoutOrNull(1_500) { waiter.await() }
            }
            // Only here: after a failed write or a cancel, the next send must try again.
            needsResync = false
        } finally {
            buffer.endResync()
        }
    }
}
