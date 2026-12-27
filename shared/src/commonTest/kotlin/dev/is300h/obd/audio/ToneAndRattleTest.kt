package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ToneAndRattleTest {
    @Test
    fun cleanSineHasLowThdAndClippedToneHasHigherThd() {
        val sr = 48_000
        val n = 8192
        val clean = DoubleArray(n) { i -> 0.4 * sin(2.0 * PI * 70.0 * i / sr) }
        val dirty = DoubleArray(n) { i ->
            val x = 1.4 * sin(2.0 * PI * 70.0 * i / sr)
            x.coerceIn(-0.5, 0.5)
        }
        val cleanThd = ToneAnalysis.thd(clean, sr, 70.0)
        val dirtyThd = ToneAnalysis.thd(dirty, sr, 70.0)
        assertTrue(cleanThd < 0.05, "clean thd $cleanThd")
        assertTrue(dirtyThd > cleanThd + 0.05, "dirty $dirtyThd clean $cleanThd")
    }

    @Test
    fun volumeFinderFlagsDistortionJump() {
        val steps = listOf(
            VolumeStep(20, 70.0, -20.0, 0.03),
            VolumeStep(24, 70.0, -16.0, 0.035),
            VolumeStep(28, 70.0, -12.0, 0.09),
        )
        val result = CleanVolumeFinder.evaluate(steps)
        assertEquals(28, result.jumpVolume)
        assertEquals(24, result.ceilingVolume)
        assertTrue(result.summary.contains("approximate"))
    }

    @Test
    fun rattleFinderLogsBuzzAndUserMark() {
        val sr = 48_000
        val n = 4096
        val buzz = DoubleArray(n) { i ->
            0.3 * sin(2.0 * PI * 70.0 * i / sr) + 0.25 * sin(2.0 * PI * 113.0 * i / sr)
        }
        val marker = RattleFinder.analyzeWindow(buzz, sr, 70.0)
        assertNotNull(marker)
        val heard = RattleFinder.analyzeWindow(DoubleArray(n) { 0.0 }, sr, 90.0, userHeard = true)
        assertNotNull(heard)
        assertTrue(heard.userHeard)
        val report = RattleFinder.report(listOf(marker, heard))
        assertTrue(report.summary.contains("Hz"))
        assertTrue(RattleFinder.sweepHz(0.0, 10.0) < 25.0)
        assertTrue(RattleFinder.sweepHz(10.0, 10.0) > 190.0)
    }
}
