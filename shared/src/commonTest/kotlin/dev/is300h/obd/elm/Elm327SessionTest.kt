package dev.is300h.obd.elm

import dev.is300h.obd.connection.MockObdTransport
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking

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
