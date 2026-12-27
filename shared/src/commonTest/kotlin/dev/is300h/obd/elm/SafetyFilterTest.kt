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
        assertTrue(SafetyFilter.checkHeader("18DAF110").allowed)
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
