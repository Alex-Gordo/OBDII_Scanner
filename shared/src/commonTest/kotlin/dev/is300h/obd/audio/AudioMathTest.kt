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
        val named = demo.withLabel("stock baseline")
        val roundTrip = AudioSessionCodec.decode(AudioSessionCodec.encode(named))
        assertEquals(named.profileId, roundTrip!!.profileId)
        assertEquals(named.bands.size, roundTrip.bands.size)
        assertEquals("stock baseline", roundTrip.label)
        assertEquals(named.id, roundTrip.id)
    }

    @Test
    fun balancePrefersQuieterSide() {
        val advice = HeadUnitAdvisor.balance(leftDb = -16.0, rightDb = -20.0, frontDb = -18.0, rearDb = -18.0)
        assertTrue(advice.balance > 0)
        assertEquals(0, advice.fader)
    }

    @Test
    fun rewExportContainsFrequencyAndSpl() {
        val demo = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.FLAT, 1L, "stock baseline")
        val text = RewExport.text(demo)
        val data = text.lineSequence().filter { it.isNotBlank() && !it.startsWith("*") }.toList()
        assertTrue(data.isNotEmpty())
        val first = data.first().split(Regex("\\s+"))
        assertEquals(2, first.size)
        assertTrue(first[0].toDouble() > 0.0)
        assertTrue(RewExport.csv(demo).startsWith("frequency_hz,spl_db"))
        assertTrue(text.contains("stock baseline"))
    }

    @Test
    fun overlayComparesAnyTwoNamedSessions() {
        val stock = DemoMeasurement.measurement("is300h_2019", TargetCurveKind.FLAT, 10L, "stock baseline")
        val upgradedBands = stock.bands.map {
            if (it.centerHz == 1000.0) it.copy(db = it.db - 2.0) else it
        }
        val upgraded = stock.copy(
            label = "new speakers",
            timestampMs = 20L,
            id = AudioMeasurement.sessionId(20L, "new speakers"),
            bands = upgradedBands,
        )
        val overlay = AudioCompare.overlay(stock, upgraded)
        val mid = overlay.bands.first { it.centerHz == 1000.0 }
        assertEquals(-2.0, mid.deltaDb, 0.001)
        assertEquals(stock.id, AudioCompare.find(listOf(stock, upgraded), stock.id)!!.id)
        assertTrue(overlay.summary().contains("stock baseline"))
        assertTrue(overlay.summary().contains("new speakers"))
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
        val cut = filters.first { it.hz == 100.0 }
        assertTrue(cut.gainDb < 0)
        assertTrue(cut.q > 0.0)
        val boost = filters.firstOrNull { it.gainDb > 0 }
        if (boost != null) assertTrue(boost.gainDb <= 3.0)
        assertTrue(filters.count { it.gainDb < 0 } >= filters.count { it.gainDb > 0 })
        val exported = ParametricEq.exportText(filters)
        assertTrue(exported.contains("100.0"))
        assertTrue(exported.contains("freq_hz gain_db q"))
    }

    @Test
    fun parametricEqNeverExceedsTenFilters() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.mapIndexed { index, band ->
            band.copy(db = if (index % 2 == 0) 4.0 else -4.0)
        }
        val filters = ParametricEq.propose(measured, target, maxFilters = 10)
        assertTrue(filters.size <= 10)
        assertTrue(filters.isNotEmpty())
    }

    @Test
    fun balanceSeesALevelDifferenceBetweenTwoCaptures() {
        fun tone(amplitude: Double) = ShortArray(8192) {
            (amplitude * 32767 * kotlin.math.sin(2 * kotlin.math.PI * 1000.0 * it / 48_000)).toInt().toShort()
        }
        val left = HeadUnitAdvisor.levelDb(tone(0.5), 48_000)
        val right = HeadUnitAdvisor.levelDb(tone(0.25), 48_000)
        assertEquals(6.0, left - right, 0.3)
        assertEquals(4, HeadUnitAdvisor.balance(left, right, null, null).balance)
    }
}
