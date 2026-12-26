package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AudioMathTest {
    @Test
    fun fftPeakLandsNearToneBin() {
        val n = 2048
        val sr = 48000
        val freq = 1000.0
        val samples = DoubleArray(n) { i -> sin(2.0 * PI * freq * i / sr) }
        val mags = Fft.magnitudeSpectrum(samples)
        val peak = mags.indices.maxBy { mags[it] }
        val peakHz = peak * sr.toDouble() / n
        assertTrue(abs(peakHz - freq) < 30.0, "peak $peakHz Hz")
    }

    @Test
    fun thirdOctaveFindsOneKilohertzTone() {
        val n = 8192
        val sr = 48000
        val samples = DoubleArray(n) { i -> sin(2.0 * PI * 1000.0 * i / sr) }
        val bands = OctaveRta.analyze(samples, sr)
        val loudest = bands.maxBy { it.db }
        assertEquals(1000.0, loudest.centerHz)
        val bass = bands.first { it.centerHz == 100.0 }
        assertTrue(loudest.db > bass.db + 20.0)
    }

    @Test
    fun advisorCutsBassWhenCabinIsBoomy() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.map {
            if (it.centerHz in 63.0..160.0) it.copy(db = 4.5) else it
        }
        val advice = HeadUnitAdvisor.tone(measured, target)
        assertTrue(advice.bass < 0)
        assertEquals(0, advice.mid)
        assertTrue(advice.summary().contains("Bass"))
    }

    @Test
    fun carHouseCurveLiftsBass() {
        assertTrue(TargetCurve.targetDb(TargetCurveKind.CAR_HOUSE, 40.0) > TargetCurve.targetDb(TargetCurveKind.FLAT, 40.0))
        assertEquals(0.0, TargetCurve.targetDb(TargetCurveKind.FLAT, 1000.0))
    }

    @Test
    fun rewCalibrationParseAndApply() {
        val text = """
            * mic cal
            100 2.0
            1000 0.0
            10000 -1.0
        """.trimIndent()
        val points = MicCalibration.parse(text)
        assertEquals(3, points.size)
        assertEquals(1.0, MicCalibration.correctionDb(points, 550.0), 0.01)
        val bands = listOf(RtaBand(1000.0, 5.0))
        assertEquals(5.0, MicCalibration.apply(bands, points)[0].db, 0.001)
    }

    @Test
    fun leftOnlyNoiseIsSilentOnRight() {
        val pcm = SignalGen.pinkNoise(frames = 2048, sampleRate = 48000, channels = ChannelMode.LEFT, seed = 3)
        assertTrue(SignalGen.rms(pcm, channel = 0) > 0.01)
        assertEquals(0.0, SignalGen.rms(pcm, channel = 1), 0.0001)
    }

    @Test
    fun demoMeasurementRecommendsBassCut() {
        val demo = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.CAR_HOUSE, 1L)
        assertTrue(demo.tone.bass < 0)
        assertTrue(demo.bands.isNotEmpty())
        val roundTrip = AudioSessionCodec.decode(AudioSessionCodec.encode(demo))
        assertEquals(demo.profileId, roundTrip!!.profileId)
        assertEquals(demo.bands.size, roundTrip.bands.size)
    }

    @Test
    fun balancePrefersQuieterSide() {
        val advice = HeadUnitAdvisor.balance(leftDb = -16.0, rightDb = -20.0, frontDb = -18.0, rearDb = -18.0)
        assertTrue(advice.balance > 0)
        assertEquals(0, advice.fader)
    }

    @Test
    fun rewExportContainsFrequencyAndLevel() {
        val demo = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.FLAT, 1L, "before")
        val text = RewExport.text(demo)
        assertTrue(text.contains("1000.0"))
        assertTrue(RewExport.csv(demo).startsWith("hz,db"))
    }

    @Test
    fun parametricEqPrefersCutsAndCapsCount() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.map {
            when {
                it.centerHz == 100.0 -> it.copy(db = 5.0)
                it.centerHz == 1000.0 -> it.copy(db = -4.0)
                else -> it
            }
        }
        val filters = ParametricEq.propose(measured, target, maxFilters = 10)
        assertTrue(filters.size <= 10)
        assertTrue(filters.any { it.hz == 100.0 && it.gainDb < 0 })
        assertTrue(ParametricEq.exportText(filters).contains("100.0 Hz"))
    }
}
