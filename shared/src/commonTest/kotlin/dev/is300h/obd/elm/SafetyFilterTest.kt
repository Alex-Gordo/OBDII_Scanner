package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafetyFilterTest {
    @Test
    fun allowsReadsAndAt() {
        assertTrue(SafetyFilter.check("ATZ").allowed)
        assertTrue(SafetyFilter.check("ATRV").allowed)
        assertTrue(SafetyFilter.check("010C").allowed)
        assertTrue(SafetyFilter.check("2181").allowed)
        assertTrue(SafetyFilter.check("221F5B").allowed)
        assertTrue(SafetyFilter.check("13").allowed)
        assertTrue(SafetyFilter.check("0200").allowed)
    }

    @Test
    fun blocksWritesAndUnlistedServices() {
        assertFalse(SafetyFilter.check("04").allowed)
        assertFalse(SafetyFilter.check("2E1234").allowed)
        assertFalse(SafetyFilter.check("3101").allowed)
        assertFalse(SafetyFilter.check("3B00").allowed)
        assertFalse(SafetyFilter.check("14").allowed)
        assertFalse(SafetyFilter.check("27").allowed)
        assertFalse(SafetyFilter.check("10").allowed)
        assertFalse(SafetyFilter.check("3001").allowed)
        assertFalse(SafetyFilter.check("2C01").allowed)
        assertFalse(SafetyFilter.check("8501").allowed)
        assertFalse(SafetyFilter.check("2301").allowed)
    }

    @Test
    fun rejectsEmbeddedLineBreaks() {
        assertFalse(SafetyFilter.check("ATZ\r04").allowed)
        assertFalse(SafetyFilter.check("ATZ\n04").allowed)
        assertFalse(SafetyFilter.check("010C\r04").allowed)
        assertFalse(SafetyFilter.checkHeader("7E2\r04").allowed)
        assertTrue(SafetyFilter.checkHeader("7E2").allowed)
    }

    @Test
    fun blocksAdapterCommandsThatChangeWhatReachesTheCar() {
        val blocked = listOf(
            "ATCAF0", "at caf0", "AT CAF 0", // typed bytes become a raw CAN frame
            "ATPP2CSV81", "ATPP 2C ON", "ATPPFFON", // permanent adapter settings
            "ATFCSD0104", "ATFCSD300000FF", // custom flow-control bytes: 01 04 is a clear frame
            "ATCEA04", "ATCEA", // extended address shifts the length byte
            "ATAL", "ATPB8101", "ATSPB", "ATWM", "ATMA", "ATD", "AT", "AT?",
        )
        blocked.forEach { assertFalse(SafetyFilter.check(it).allowed, it) }
    }

    @Test
    fun allowsEveryAdapterCommandTheAppSends() {
        val needed = listOf(
            "ATZ", "ATE0", "ATL0", "ATS0", "ATH1", "ATAT1", "ATCAF1", "ATSP6",
            "ATSH7E2", "ATCRA7EA", "ATFCSH7E2", "ATFCSD300000", "ATFCSM1",
            "ATFCSM0", "ATAR", "ATSH7DF", "ATSH 747", "ati", "ATDPN",
        )
        needed.forEach { assertTrue(SafetyFilter.check(it).allowed, it) }
    }

    @Test
    fun headersMustBeDiagnosticAddresses() {
        listOf("7DF", "7E2", "7D2", "747", "74F", "751").forEach { assertTrue(SafetyFilter.checkHeader(it).allowed, it) }
        listOf("025", "6FF", "800", "7E", "18DAF110", "GGG", "").forEach {
            assertFalse(SafetyFilter.checkHeader(it).allowed, it)
        }
        assertFalse(SafetyFilter.check("ATSH025").allowed)
        assertFalse(SafetyFilter.check("ATFCSH025").allowed)
        assertFalse(SafetyFilter.check("ATSH").allowed)
    }

    /** 750 reads the first byte as an ECU number, so 0104 would arrive as "ECU 2, clear codes". */
    @Test
    fun blocksTheSharedToyotaAddress() {
        listOf("750", " 7 50 ").forEach { assertFalse(SafetyFilter.checkHeader(it).allowed, it) }
        listOf("ATSH750", "at sh 750", "ATFCSH750", "ATCRA750").forEach {
            assertFalse(SafetyFilter.check(it).allowed, it)
        }
    }

    @Test
    fun explorerAllowsOnlyReads() {
        assertTrue(SafetyFilter.checkExplorer("0902").allowed)
        assertTrue(SafetyFilter.checkExplorer("03").allowed)
        assertFalse(SafetyFilter.checkExplorer("04").allowed)
        assertFalse(SafetyFilter.checkExplorer("2F01").allowed)
        assertFalse(SafetyFilter.checkExplorer("3D00").allowed)
        assertFalse(SafetyFilter.checkExplorer("3001").allowed)
        assertFalse(SafetyFilter.checkExplorer("ATZ").allowed)
    }
}
