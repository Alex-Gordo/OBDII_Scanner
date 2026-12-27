package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VoltageDiffTest {
    @Test
    fun mixedEsBlocksUsePairDelta() {
        val blocks = listOf(16.10, 16.04, 32.12, 32.06, 32.18, 16.06)
        val diff = VoltageDiff.evaluate(blocks)
        assertTrue(diff.mixedWidths)
        assertTrue(diff.rawDeltaV!! > 10.0)
        assertTrue(diff.pairDeltaV!! < 0.30)
        assertEquals(VoltageDiff.Band.HEALTHY, diff.band)
    }

    @Test
    fun pairBlockWatchBand() {
        val diff = VoltageDiff.evaluate(listOf(14.40, 14.52, 14.38, 14.41))
        assertFalse(diff.mixedWidths)
        assertEquals(0.14, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HEALTHY, diff.band)
        assertEquals(VoltageDiff.Band.WATCH, VoltageDiff.bandFor(0.25))
        assertEquals(VoltageDiff.Band.HIGH, VoltageDiff.bandFor(0.40))
    }

    @Test
    fun aHalfDeadBlockInAnIsPackIsNotTakenForANarrowBlock() {
        val diff = VoltageDiff.evaluate(listOf(7.2) + List(15) { 14.4 })
        assertFalse(diff.mixedWidths)
        assertEquals(7.2, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HIGH, diff.band)
    }

    @Test
    fun mixedPackKeepsDriftThatCrossesSixteenVolts() {
        val diff = VoltageDiff.evaluate(listOf(15.80, 15.85, 16.20, 16.25, 32.10, 32.12))
        assertTrue(diff.mixedWidths)
        assertEquals(0.45, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HIGH, diff.band)

        val weakBlock = VoltageDiff.evaluate(listOf(12.0, 16.1, 16.1, 32.1, 32.1))
        assertEquals(4.1, weakBlock.pairDeltaV!!, 0.001)
    }
}
