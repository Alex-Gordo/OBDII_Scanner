package dev.is300h.obd.elm

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Collects adapter bytes and hands a finished reply to whoever waits for the prompt. */
internal class ReplyBuffer {
    private val lock = Mutex()
    private val text = StringBuilder()
    private var promptWait: CompletableDeferred<String>? = null
    private var resyncWait: CompletableDeferred<Unit>? = null

    suspend fun receive(bytes: ByteArray) {
        val chunk = bytes.decodeToString()
        var ready: String? = null
        var resync: CompletableDeferred<Unit>? = null
        var prompt: CompletableDeferred<String>? = null
        lock.withLock {
            text.append(chunk)
            if (chunk.contains('>')) {
                ready = text.toString()
                text.clear()
                resync = resyncWait
                prompt = if (resync == null) promptWait else null
            }
        }
        ready?.let { reply ->
            resync?.complete(Unit) ?: prompt?.complete(reply)
        }
    }

    /** Drop old text and wait for the reply to the command that is about to be sent. */
    suspend fun expectReply(): CompletableDeferred<String> {
        val waiter = CompletableDeferred<String>()
        lock.withLock {
            text.clear()
            promptWait = waiter
        }
        return waiter
    }

    /** Wait for a prompt that belongs to an earlier command. */
    suspend fun expectLatePrompt(): CompletableDeferred<Unit> {
        val waiter = CompletableDeferred<Unit>()
        lock.withLock { resyncWait = waiter }
        return waiter
    }

    fun forgetReply() {
        promptWait = null
    }

    suspend fun partial(): String = lock.withLock { text.toString() }

    suspend fun endResync() {
        resyncWait = null
        lock.withLock { text.clear() }
    }

    suspend fun reset() {
        promptWait = null
        endResync()
    }
}
