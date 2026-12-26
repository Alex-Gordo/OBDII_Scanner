package dev.is300h.obd.cluster

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LfaMathTest {
    @Test
    fun zeroIsNearBottomAndFourIsNearTop() {
        val zero = LfaMath.needleDegrees(0f)
        val four = LfaMath.needleDegrees(4_000f)
        val eight = LfaMath.needleDegrees(8_000f)
        assertTrue(zero in 85f..100f, "0 rpm should sit at the bottom, was $zero")
        assertTrue(four in 230f..260f, "4,000 rpm should sit near the top, was $four")
        val eightNorm = if (eight > 360f) eight - 360f else eight
        assertTrue(eightNorm in 20f..50f, "8,000 rpm should sit lower-right, was $eight")
    }

    @Test
    fun offsetHubStillAimsAtTheScaleMark() {
        val hub = 40f
        val radius = 100f
        val aim = LfaMath.needleAimDegrees(0f, hub, radius)
        assertTrue(aim in 80f..110f, "idle needle should aim down toward 0, was $aim")
        val top = LfaMath.needleAimDegrees(4_000f, hub, radius)
        assertTrue(top in 230f..280f, "mid needle should aim up toward the scale, was $top")
    }

    @Test
    fun needleSpringSettlesWithoutChangingDirectionForever() {
        var pos = 0f
        var vel = 0f
        repeat(40) {
            val next = LfaMath.needleSpring(pos, vel, 3_000f, 1f / 60f)
            pos = next.first
            vel = next.second
        }
        assertTrue(pos in 2_850f..3_150f, "needle should settle near the target, was $pos")
    }

    @Test
    fun evBelowThreshold() {
        assertTrue(LfaMath.isEv(0f))
        assertTrue(LfaMath.isEv(399f))
        assertFalse(LfaMath.isEv(400f))
    }

    @Test
    fun powerMeterClamps() {
        assertEquals(-1f, LfaMath.powerFraction(-80f))
        assertEquals(0f, LfaMath.powerFraction(0f))
        assertEquals(1f, LfaMath.powerFraction(90f))
    }

    @Test
    fun startupHoldsThenSweepsToRedline() {
        assertEquals(0f, LfaMath.startupNeedleRpm(0.2f, 1_200f), 0.1f)
        assertEquals(6_000f, LfaMath.startupNeedleRpm(0.74f, 1_200f), 1f)
        assertEquals(1_200f, LfaMath.startupNeedleRpm(1f, 1_200f), 0.1f)
    }

    @Test
    fun slideOvershootsThenSettles() {
        assertEquals(0f, LfaMath.slideOut(0f), 0.001f)
        val peak = LfaMath.slideOut(LfaMath.SLIDE_PEAK_MS.toFloat())
        assertTrue(peak in 1.25f..1.30f, "spring peak should overshoot by 25-30%, was $peak")
        assertTrue(LfaMath.slideOut(1_000f) < 1f, "return should bounce through the target")
        assertTrue(LfaMath.slideBack(LfaMath.SLIDE_PEAK_MS.toFloat()) < 0f)
        assertTrue(kotlin.math.abs(LfaMath.slideOut(LfaMath.slideSettledMs().toFloat()) - 1f) < 0.02f)
        assertTrue(LfaMath.slideSettledMs() in 1_150..1_250)
    }

    @Test
    fun dotsLeadTheRing() {
        assertEquals(0f, LfaMath.dotReveal(0f, 0), 0.001f)
        assertEquals(1f, LfaMath.dotReveal(0.2f, 0), 0.001f)
        assertEquals(0f, LfaMath.dotReveal(0.2f, LfaMath.TICK_COUNT - 1), 0.001f)
        assertEquals(0f, LfaMath.ringJoin(0.2f), 0.001f)
        assertEquals(1f, LfaMath.ringJoin(0.7f), 0.001f)
        assertEquals(0f, LfaMath.sideGaugeReveal(0.5f), 0.001f)
        assertEquals(1f, LfaMath.sideGaugeReveal(1f), 0.001f)
    }
}
