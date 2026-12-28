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
    fun revsHangThenDropWithinATenthOfASecond() {
        assertTrue(starts.size >= 3, "only ${starts.size} upshifts")
        for (at in starts) {
            val before = ticks[at].out.rpm
            val settled = ticks[at + 60].out.rpm
            val gripped = ticks[at + 10].out.rpm
            val after = ticks[at + 21].out.rpm
            assertTrue(settled < before * 0.85f, "drop $before -> $settled")
            assertTrue(gripped > before * 0.93f, "revs should hang while the clutch is open, $before -> $gripped")
            assertTrue(before - after > (before - settled) * 0.95f, "after 210 ms $before -> $after, settles at $settled")
        }
    }

    @Test
    fun theNeedleKeepsUpWithTheDrop() {
        for (at in starts) {
            var needle = ticks[at].out.rpm
            // 60 frames a second against 100 gearbox steps.
            for (frame in 1..15) needle = LfaMath.needleSnap(needle, ticks[at + frame * 100 / 60].out.rpm, 1f / 60f)
            val before = ticks[at].out.rpm
            val settled = ticks[at + 60].out.rpm
            assertTrue(before - needle > (before - settled) * 0.9f, "needle at $needle after 250 ms, $before -> $settled")
        }
    }

    @Test
    fun revsNeverRiseBeforeTheNewGearIsIn() {
        for (at in starts) {
            assertTrue(ticks[at + 9].out.sparkCut && !ticks[at + 12].out.sparkCut)
            for (i in at + 2..at + 20) assertTrue(ticks[i].out.rpm <= ticks[i - 1].out.rpm + 5f, "rose at ${ticks[i].t}")
        }
    }
}
