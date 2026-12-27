package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RevHistoryTest {
    private val history = RevHistory()

    /** One entry every 10 ms: rpm is ten times the step, gear changes at step 100. */
    private fun fill(steps: Int) = repeat(steps) { history.add(it / 100.0, it * 10f, if (it < 100) 1 else 2) }

    @Test
    fun looksBackByTheAudioDelay() {
        fill(300)
        assertEquals(2_990f, history.heard(2.99, 0f)!!.rpm, 0.5f)
        assertEquals(2_790f, history.heard(2.99, 0.2f)!!.rpm, 0.5f)
        assertEquals(2_785f, history.heard(2.99, 0.205f)!!.rpm, 0.5f)
    }

    @Test
    fun theGearChangesWhenTheShiftIsHeard() {
        fill(111)
        assertEquals(2, history.heard(1.10, 0f)!!.gear)
        assertEquals(1, history.heard(1.10, 0.2f)!!.gear)
    }

    @Test
    fun aDelayLongerThanTheHistoryGivesTheOldestEntry() {
        fill(5)
        assertEquals(0f, history.heard(0.04, 0.4f)!!.rpm)
        fill(300)
        assertEquals((300 - 128) * 10f, history.heard(2.99, 5f)!!.rpm)
    }

    @Test
    fun aStoppedGearboxReadsAsNothing() {
        assertNull(history.heard(0.0, 0f))
        fill(10)
        assertNull(history.heard(0.5, 0f))
        history.clear()
        assertNull(history.heard(0.09, 0f))
    }
}
