package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class ElmResyncTest {
    @Test
    fun timeoutReturnsTimeout() = runBlocking {
        val transport = ScriptedTransport { _, _ -> }
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        val raw = session.send("010C", timeoutMs = 150)
        assertTrue(raw.contains("TIMEOUT"), raw)
        session.close()
    }

    @Test
    fun lateReplyIsNotMatchedToTheNextCommand() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default)
        val transport = ScriptedTransport { command, emit ->
            when (command) {
                "010C" -> scope.launch {
                    delay(350)
                    emit("410C1AF8\r>")
                }
                "010D" -> emit("410D32\r>")
                else -> emit("OK\r>")
            }
        }
        val session = Elm327Session(transport, scope)
        session.open()
        val first = session.send("010C", timeoutMs = 120)
        assertTrue(first.contains("TIMEOUT"), first)
        val second = session.send("010D", timeoutMs = 1_000)
        assertTrue(second.contains("410D32"), second)
        assertTrue(!second.contains("410C1AF8"), second)
        session.close()
    }

    @Test
    fun cancellationIsNotReportedAsTimeout() = runBlocking {
        val transport = ScriptedTransport { _, _ -> }
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        val pending = async { session.send("010C", timeoutMs = 5_000) }
        delay(40)
        pending.cancelAndJoin()
        assertTrue(pending.isCancelled)
        session.close()
    }

    @Test
    fun replyToAFailedWriteIsNotMatchedToTheNextCommand() = runBlocking {
        val scope = CoroutineScope(Dispatchers.Default)
        // The adapter receives 010C and answers late, but the phone sees the write fail.
        val transport = ScriptedTransport(failWriteOf = "010C") { command, emit ->
            when (command) {
                "010C" -> scope.launch {
                    delay(150)
                    emit("410C1AF8\r>")
                }
                "010D" -> {
                    delay(300)
                    emit("410D32\r>")
                }
                else -> emit("OK\r>")
            }
        }
        val session = Elm327Session(transport, scope)
        session.open()
        assertFailsWith<IllegalStateException> { session.send("010C") }
        val next = session.send("010D", timeoutMs = 1_000)
        assertTrue(next.contains("410D32"), next)
        assertTrue(!next.contains("410C1AF8"), next)
        session.close()
    }
}
