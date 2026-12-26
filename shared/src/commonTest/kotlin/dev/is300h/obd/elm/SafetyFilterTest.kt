package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafetyFilterTest {
    @Test
    fun allowsReadsAndAt() {
        assertTrue(SafetyFilter.check("ATZ").allowed)
        assertTrue(SafetyFilter.check("010C").allowed)
        assertTrue(SafetyFilter.check("2181").allowed)
        assertTrue(SafetyFilter.check("221F5B").allowed)
    }

    @Test
    fun blocksWrites() {
        assertFalse(SafetyFilter.check("04").allowed)
        assertFalse(SafetyFilter.check("2E1234").allowed)
        assertFalse(SafetyFilter.check("3101").allowed)
        assertFalse(SafetyFilter.check("3B00").allowed)
        assertFalse(SafetyFilter.check("14").allowed)
        assertFalse(SafetyFilter.check("27").allowed)
        assertFalse(SafetyFilter.check("10").allowed)
    }

    @Test
    fun explorerAllowsOnlyReads() {
        assertTrue(SafetyFilter.checkExplorer("0902").allowed)
        assertTrue(SafetyFilter.checkExplorer("03").allowed)
        assertFalse(SafetyFilter.checkExplorer("04").allowed)
        assertFalse(SafetyFilter.checkExplorer("2F01").allowed)
        assertFalse(SafetyFilter.checkExplorer("3D00").allowed)
    }
}
