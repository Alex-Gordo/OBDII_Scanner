package dev.is300h.obd.audio

import dev.is300h.obd.cluster.LfaMath
import kotlin.test.Test
import kotlin.test.assertTrue

/** An upshift has to look and sound like a snap, not a glide. */
class ShiftMotionTest {
    private val ticks = driveGearbox(14f, pedal = { 0.9f }, speed = { it * 9f })

    /** Index of the last step before each upshift starts to cut the spark. */
    private val starts = ticks.indices.drop(1).filter { ticks[it].out.sparkCut && !ticks[it - 1].out.sparkCut }.map { it - 1 }

    @Test
    fun revsDropWithinATenthOfASecond() {
        assertTrue(starts.size >= 3, "only ${starts.size} upshifts")
        for (at in starts) {
            val before = ticks[at].out.rpm
            val settled = ticks[at + 60].out.rpm
            val after = ticks[at + 10].out.rpm
            assertTrue(settled < before * 0.85f, "drop $before -> $settled")
            assertTrue(before - after > (before - settled) * 0.95f, "after 100 ms $before -> $after, settles at $settled")
        }
    }

    @Test
    fun theNeedleKeepsUpWithTheDrop() {
        for (at in starts) {
            var needle = ticks[at].out.rpm
            // 60 frames a second against 100 gearbox steps.
            for (frame in 1..8) needle = LfaMath.needleSnap(needle, ticks[at + frame * 100 / 60].out.rpm, 1f / 60f)
            val before = ticks[at].out.rpm
            val settled = ticks[at + 60].out.rpm
            assertTrue(before - needle > (before - settled) * 0.9f, "needle at $needle after 133 ms, $before -> $settled")
        }
    }

    @Test
    fun revsNeverRiseWhileTheSparkIsCutBeforeTheGearGrips() {
        for (at in starts) {
            for (i in at + 2..at + 9) assertTrue(ticks[i].out.rpm <= ticks[i - 1].out.rpm + 5f, "rose at ${ticks[i].t}")
        }
    }
}
