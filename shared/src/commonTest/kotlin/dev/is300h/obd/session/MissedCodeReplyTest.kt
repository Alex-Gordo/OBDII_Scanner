package dev.is300h.obd.session

import dev.is300h.obd.alerts.AlertEngine
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ScriptedTransport
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.DtcDecoder.Kind
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** Silence is not "no codes". */
class MissedCodeReplyTest {
    private val answers = mutableMapOf<String, String>()

    private fun read(vararg replies: Pair<String, String>): DtcBundle = runBlocking {
        answers.clear()
        answers += replies
        val session = Elm327Session(
            ScriptedTransport { command, emit ->
                emit(if (command.startsWith("AT")) "OK\r\r>" else (answers[command] ?: "NO DATA") + "\r\r>")
            },
            CoroutineScope(Dispatchers.Default),
        )
        session.open()
        DiagnosticPoller(session).readDtcs(VehicleProfiles.GENERIC).also { session.close() }
    }

    @Test
    fun oneMissedAnswerDoesNotRaiseTheSameCodeAgain() {
        val alerts = AlertEngine()
        var known = emptyList<DtcDecoder.Dtc>()
        val found = arrayOf("03" to "7E80443010A80", "07" to "7E8024700", "0A" to "7E8044A010A80")
        val raised = listOf(read(*found), read(), read(*found)).map { reading ->
            known = reading.knownCodes(known)
            assertEquals(setOf("P0A80"), known.map { it.code }.toSet())
            alerts.evaluate(0, Mode01Decoder.LiveSample(), HybridSnapshot(), known).size
        }
        assertEquals(listOf(1, 0, 0), raised)
    }

    @Test
    fun silenceAndRefusalsMakeTheRequiredListsIncomplete() {
        assertEquals(setOf(Kind.STORED, Kind.PENDING), read().incomplete)
        assertEquals(setOf(Kind.STORED, Kind.PENDING), read("03" to "7E8037F0311", "07" to "7E8037F0711").incomplete)
    }

    @Test
    fun anEmptyListStillClearsTheCodes() {
        val before = listOf(DtcDecoder.Dtc("P0A80", Kind.STORED, "test"))
        val empty = read("03" to "7E8024300", "07" to "7E8024700")
        assertTrue(empty.incomplete.isEmpty())
        assertTrue(empty.knownCodes(before).isEmpty())
    }
}
