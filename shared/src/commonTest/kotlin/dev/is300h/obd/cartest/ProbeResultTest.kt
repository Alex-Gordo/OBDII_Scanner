package dev.is300h.obd.cartest

import dev.is300h.obd.elm.SafetyFilter
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProbeResultTest {
    private val charge = CarProbe(CarUnit.MOTORS, "221F5B", "Battery charge")

    private fun of(raw: String) = ProbeResult.of(charge, raw).let { it.outcome to it.detail }

    @Test
    fun aMatchingReplyIsAnAnswer() {
        assertEquals(ProbeOutcome.ANSWERED to "92", of("7DA0462 1F5B92\r\r>".replace(" ", "")))
        assertEquals(ProbeOutcome.ANSWERED to "92", of("7DA037F2278\r7DA04621F5B92\r\r>"), "asking for more time is no answer")
    }

    @Test
    fun aRefusalIsNotSilence() {
        assertEquals(ProbeOutcome.REFUSED to "7F 22 31", of("7DA037F2231\r\r>"))
        assertEquals(ProbeOutcome.SILENT to "", of("NO DATA\r\r>"))
    }

    @Test
    fun anythingElseIsUnclearAndKept() {
        assertEquals(ProbeOutcome.UNCLEAR to "CAN ERROR", of("CAN ERROR\r\r>"))
        assertEquals(ProbeOutcome.UNCLEAR to "?", of("?\r\r>"))
        assertEquals(ProbeOutcome.UNCLEAR to "TIMEOUT", of("TIMEOUT"))
        assertEquals(ProbeOutcome.UNCLEAR, of("7EA04621F5B92\r\r>").first, "another unit's reply")
        assertEquals(ProbeOutcome.UNCLEAR to "62 1F 5C 92", of("7DA04621F5C92\r\r>"), "a reply to another question")
        assertEquals(ProbeOutcome.UNCLEAR, of("7DA1014621F5B010203\r\r>").first, "the rest is missing")
    }

    @Test
    fun aStandardQuestionMayBeAnsweredByAnyUnit() {
        val coolant = CarProbe(CarUnit.STANDARD, "0105", "Coolant")
        assertEquals("80", ProbeResult.of(coolant, "7E8037F0112\r7EA03410580\r\r>").detail)
        assertEquals(ProbeOutcome.REFUSED, ProbeResult.of(coolant, "7E8037F0112\r\r>").outcome)
    }

    @Test
    fun theListIsSafeUniqueAndCoversWhatTheAppAsks() {
        val asked = HYBRID_PROBES.map { it.unit.requestId to it.request }
        assertEquals(asked.size, asked.toSet().size)
        for (probe in HYBRID_PROBES) {
            assertTrue(SafetyFilter.check(probe.request).allowed, probe.request)
            assertTrue(probe.request.take(2) in setOf("01", "21", "22"), probe.request)
        }
        for (unit in CarUnit.entries) assertTrue(SafetyFilter.checkHeader(unit.requestId).allowed && SafetyFilter.checkHeader(unit.replyId).allowed)
        for (query in VehicleProfiles.ALL.flatMap { it.hybridQueries + it.powertrainQueries }) {
            assertTrue(query.requestHeader to query.request in asked, "${query.requestHeader} ${query.request}")
        }
    }
}
