package dev.is300h.obd.cluster

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Start-up show, menu slide, and the light behind the needle. */
class LfaMotionTest {
    @Test
    fun trailLagsTheNeedleThenCatchesUp() {
        var trail = 1_000f
        trail = LfaLight.trailFollow(trail, 5_000f, 1f / 60f)
        assertTrue(trail in 1_001f..2_000f, "trail should lag, was $trail")
        repeat(180) { trail = LfaLight.trailFollow(trail, 5_000f, 1f / 60f) }
        assertEquals(5_000f, trail, 5f)
    }

    @Test
    fun trailGoesBlueAmberRed() {
        assertEquals(0f, LfaLight.trailHeat(1_000f, sport = false))
        assertEquals(1f, LfaLight.trailHeat(4_700f, sport = false), 0.001f)
        assertEquals(2f, LfaLight.trailHeat(7_000f, sport = false))
        assertTrue(LfaLight.trailHeat(3_000f, sport = true) > LfaLight.trailHeat(3_000f, sport = false))
    }

    @Test
    fun haloOnlyGlowsAtHighRevs() {
        assertEquals(0f, LfaLight.haloStrength(3_000f, sport = false))
        assertEquals(1f, LfaLight.haloStrength(6_800f, sport = false))
    }

    @Test
    fun startupHoldsThenSweepsToRedline() {
        assertEquals(0f, LfaStartup.needleRpm(0.2f, 1_200f), 0.1f)
        assertEquals(6_000f, LfaStartup.needleRpm(0.74f, 1_200f), 1f)
        assertEquals(1_200f, LfaStartup.needleRpm(1f, 1_200f), 0.1f)
    }

    @Test
    fun slideOvershootsThenSettles() {
        assertEquals(0f, LfaSlide.out(0f), 0.001f)
        val peak = LfaSlide.out(LfaSlide.PEAK_MS.toFloat())
        assertTrue(peak in 1.25f..1.30f, "spring peak should overshoot by 25-30%, was $peak")
        assertTrue(LfaSlide.out(1_000f) < 1f, "return should bounce through the target")
        assertTrue(LfaSlide.back(LfaSlide.PEAK_MS.toFloat()) < 0f)
        assertTrue(abs(LfaSlide.out(LfaSlide.settledMs().toFloat()) - 1f) < 0.02f)
        assertTrue(LfaSlide.settledMs() in 1_150..1_250)
    }

    @Test
    fun dotsLeadTheRing() {
        assertEquals(0f, LfaStartup.dotReveal(0f, 0), 0.001f)
        assertEquals(1f, LfaStartup.dotReveal(0.2f, 0), 0.001f)
        assertEquals(0f, LfaStartup.dotReveal(0.2f, LfaStartup.TICK_COUNT - 1), 0.001f)
        assertEquals(0f, LfaStartup.ringJoin(0.2f), 0.001f)
        assertEquals(1f, LfaStartup.ringJoin(0.7f), 0.001f)
        assertEquals(0f, LfaStartup.sideGaugeReveal(0.5f), 0.001f)
        assertEquals(1f, LfaStartup.sideGaugeReveal(1f), 0.001f)
    }
}
