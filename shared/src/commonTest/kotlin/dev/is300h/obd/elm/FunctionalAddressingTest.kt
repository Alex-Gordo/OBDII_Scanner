package dev.is300h.obd.elm

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

class FunctionalAddressingTest {
    private val sent = mutableListOf<String>()
    private var answer: (String) -> String? = { if (it.startsWith("AT")) "OK\r>" else "NO DATA\r>" }

    private fun restores() = sent.count { it == "ATSH7DF" }

    private fun session(block: suspend (Elm327Session) -> Unit) = runBlocking {
        val transport = ScriptedTransport { command, emit ->
            sent += command
            answer(command)?.let { emit(it) }
        }
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        block(session)
        session.close()
    }

    @Test
    fun isNotSentAgainWhileItIsInPlace() = session {
        it.restoreFunctional()
        it.send("010C")
        it.restoreFunctional()
        assertEquals(1, restores())
    }

    @Test
    fun isSentAgainAfterAnotherEcuWasSelected() = session {
        it.restoreFunctional()
        it.selectEcu("7E2", "7EA")
        it.restoreFunctional()
        assertEquals(2, restores())
    }

    @Test
    fun isSentAgainAfterATimeout() = session {
        it.restoreFunctional()
        answer = { command -> if (command == "010C") null else "OK\r>" }
        it.send("010C", timeoutMs = 50)
        it.restoreFunctional()
        assertEquals(2, restores())
    }

    @Test
    fun isSentAgainAfterTheAdapterRestarted() = session {
        it.restoreFunctional()
        answer = { command -> if (command == "010C") "ELM327 v1.5\r>" else "OK\r>" }
        it.send("010C")
        it.restoreFunctional()
        assertEquals(2, restores())
    }

    @Test
    fun isTriedAgainWhenTheAdapterRefusedIt() = session {
        answer = { command -> if (command == "ATAR") "?\r>" else "OK\r>" }
        it.restoreFunctional()
        it.restoreFunctional()
        assertEquals(2, restores())
    }

    private fun flowSetups() = sent.count { it == "ATFCSM1" }

    @Test
    fun theFlowControlStaysForTheNextEcu() = session {
        it.selectEcu("7E2", "7EA")
        it.send("2181")
        it.selectEcu("7D2", "7DA")
        assertEquals(1, flowSetups())
        assertEquals(listOf("ATSH7D2", "ATCRA7DA", "ATFCSH7D2"), sent.takeLast(3))
    }

    @Test
    fun theFlowControlIsSetAgainAfterAnyDoubt() = session {
        it.selectEcu("7E2", "7EA")
        it.restoreFunctional()
        it.selectEcu("7E2", "7EA")
        assertEquals(2, flowSetups())
        answer = { command -> if (command == "2181") null else "OK\r>" }
        it.send("2181", timeoutMs = 50)
        it.selectEcu("7D2", "7DA")
        assertEquals(3, flowSetups())
        answer = { command -> if (command == "2181") "ELM327 v1.5\r>" else "OK\r>" }
        it.send("2181")
        it.selectEcu("7D2", "7DA")
        assertEquals(4, flowSetups())
    }

    @Test
    fun aRefusedFlowControlIsTriedAgain() = session {
        answer = { command -> if (command == "ATFCSM1") "?\r>" else "OK\r>" }
        it.selectEcu("7E2", "7EA")
        it.selectEcu("7D2", "7DA")
        assertEquals(2, flowSetups())
    }
}
