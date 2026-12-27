package dev.is300h.obd.elm

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class Elm327SessionTest {
    @Test
    fun waitsForPromptAcrossChunks() = runBlocking {
        val transport = ScriptedTransport { command, emit ->
            if (command == "010C") {
                emit("41")
                delay(20)
                emit("0C1AF8\r>")
            } else {
                emit("OK\r>")
            }
        }
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        val raw = session.send("010C", timeoutMs = 1_000)
        assertTrue(raw.contains("410C1AF8"), raw)
        session.close()
    }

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

    @Test
    fun initializeRejectsASilentAdapter() = runBlocking {
        val transport = ScriptedTransport { _, _ -> }
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        assertFailsWith<IllegalStateException> { session.initialize(atzTimeoutMs = 200) }
        session.close()
    }

    @Test
    fun typedResetRestoresTheSetup() = runBlocking {
        val session = Elm327Session(MockObdTransport(), CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.sendTyped("at z")
        assertTrue(session.send("010C").startsWith("7E8"), "headers are on and the echo is off")
        session.close()
    }

    @Test
    fun aRejectedHeaderStopsTheRequestThatWouldFollow() = runBlocking {
        val session = Elm327Session(MockObdTransport(), CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        assertFailsWith<IllegalArgumentException> { session.selectEcu("7F8", "800") }
        session.close()
    }
}

private class ScriptedTransport(
    private val failWriteOf: String? = null,
    private val respond: suspend (String, suspend (String) -> Unit) -> Unit,
) : ObdTransport {
    override val id: String = "scripted"
    override val displayName: String = "Scripted adapter"
    override val kind: TransportKind = TransportKind.MOCK
    private val _incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 16)
    override val incoming: Flow<ByteArray> = _incoming
    override var isConnected: Boolean = false
        private set
    private val scope = CoroutineScope(Dispatchers.Default)

    override suspend fun connect() {
        isConnected = true
    }

    override suspend fun disconnect() {
        isConnected = false
    }

    override suspend fun write(data: ByteArray) {
        val command = data.decodeToString().trim().trimEnd('\r', '\n')
        scope.launch {
            respond(command) { chunk -> _incoming.emit(chunk.encodeToByteArray()) }
        }
        check(command != failWriteOf) { "BLE write timed out" }
    }
}
