package dev.is300h.obd.audio

import dev.is300h.obd.pid.VoltageTrend
import dev.is300h.obd.pid.VoltageTrendSnapshot
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class RoadmapAudioTest {
    @Test
    fun rockMetalCurvePunchesMidbassWithoutChasingSub40() {
        assertTrue(TargetCurve.targetDb(TargetCurveKind.ROCK_METAL, 80.0) > TargetCurve.targetDb(TargetCurveKind.FLAT, 80.0))
        assertTrue(TargetCurve.targetDb(TargetCurveKind.ROCK_METAL, 25.0) < TargetCurve.targetDb(TargetCurveKind.FLAT, 25.0))
        assertTrue(TargetCurve.targetDb(TargetCurveKind.ROCK_METAL, 3150.0) > 0.0)
        assertEquals(TargetCurveKind.ROCK_METAL, AudioSystemPresets.STAGE1.defaultTarget)
        assertTrue(AudioSystemPresets.STAGE1.stage1ControlsOnly)
        assertTrue(AudioSystemPresets.STAGE1.tuningNotes().any { it.contains("no crossover") })
    }

    @Test
    fun polarityOnsetIgnoresBluetoothDelay() {
        val sr = 48_000
        val tones = listOf(500.0, 2500.0)
        val tone = SignalGen.toneSequence(tones, sr)
        val delay = (0.30 * sr).toInt()
        val pcm = ShortArray(delay + tone.size / 2)
        for (i in 0 until tone.size / 2) pcm[delay + i] = tone[i * 2]
        val levels = PolarityCheck.levelsFromMono(pcm, sr, tones)
        assertEquals(2, levels.size)
        assertTrue(levels[0].db > -40.0, "500 Hz tone was ${levels[0].db}")
        assertTrue(levels[1].db > -40.0, "2500 Hz tone was ${levels[1].db}")
        assertTrue(PolarityCheck.toneOnset(pcm, sr) in (delay - sr / 50)..(delay + sr / 50))
    }

    @Test
    fun polarityRecommendKeepsLouderConfig() {
        val a = PolarityCapture(
            PolarityTestKind.DOOR_AB,
            PolarityConfig.A,
            listOf(ToneLevel(3150.0, -20.0), ToneLevel(500.0, -18.0)),
        )
        val b = PolarityCapture(
            PolarityTestKind.DOOR_AB,
            PolarityConfig.B,
            listOf(ToneLevel(3150.0, -16.0), ToneLevel(500.0, -17.5)),
        )
        val result = PolarityCheck.recommend(a, b)
        assertEquals(PolarityConfig.B, result.winner)
        assertEquals(3150.0, result.criticalHz)
        assertTrue(result.summary.contains("config B"))
    }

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

    @Test
    fun stage2ReportComparesSub50AndPunchBands() {
        val bands = OctaveRta.CENTERS_HZ.map { hz ->
            val db = when {
                hz < 50.0 -> -12.0
                hz in 60.0..100.0 -> -4.0
                else -> -8.0
            }
            RtaBand(hz, db)
        }
        val report = Stage2Decision.evaluate(bands)
        assertTrue(report.punchMinusSubDb > 5.0)
        assertTrue(report.summary.contains("Ears decide"))
    }

    @Test
    fun voltageTrendTracksSag() {
        val trend = VoltageTrend(capacity = 4)
        trend.add(1, 12.6)
        trend.add(2, 12.1)
        trend.add(3, 12.4)
        val snap = trend.snapshot()
        assertEquals(12.4, snap.latestV)
        assertEquals(12.1, snap.minV)
        assertEquals(12.6, snap.maxV)
        assertTrue((snap.sagV ?: 0.0) > 0.4)
        assertTrue(VoltageTrendSnapshot.NOTE.contains("0142"))
    }

    @Test
    fun sessionLabelsIncludeRoadmapNames() {
        assertTrue(AudioSystemPresets.SESSION_LABELS.contains("stock + JBL dash (before doors)"))
        assertTrue(AudioSystemPresets.SESSION_LABELS.contains("after Helix + deadening"))
        assertTrue(AudioSystemPresets.SESSION_LABELS.contains("after 1 week"))
    }
}
