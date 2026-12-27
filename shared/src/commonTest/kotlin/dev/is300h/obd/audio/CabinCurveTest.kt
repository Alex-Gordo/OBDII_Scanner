package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A microphone capture of the app's own pink noise, through speakers with a known response. */
class CabinCurveTest {
    private val rate = 48_000

    private fun perfectSpeakers(seed: Int = 1): DoubleArray {
        val stereo = SignalGen.pinkNoise(3 * rate, rate, ChannelMode.BOTH, seed)
        return DoubleArray(stereo.size / 2) { stereo[it * 2] / 32768.0 }
    }

    @Test
    fun perfectSpeakersMeasureFlat() {
        for (seed in 1..5) {
            val bands = OctaveRta.smooth(OctaveRta.normalizeMidband(OctaveRta.analyzeCapture(perfectSpeakers(seed), rate)))
            bands.filter { it.centerHz in 50.0..12_500.0 }.forEach {
                assertTrue(abs(it.db) < 2.0, "${it.centerHz} Hz reads ${it.db} dB with seed $seed")
            }
            val advice = HeadUnitAdvisor.tone(bands, TargetCurve.bands(TargetCurveKind.FLAT))
            assertEquals("Bass 0, Mid 0, Treble 0", advice.summary())
        }
    }

    @Test
    fun aLateStartDoesNotChangeTheLevel() {
        val sound = perfectSpeakers()
        val delay = rate * 3 / 10
        val late = DoubleArray(sound.size) { if (it < delay) 0.0 else sound[it - delay] }
        val onTime = HeadUnitAdvisor.overallDb(OctaveRta.analyzeCapture(sound, rate))
        assertEquals(onTime, HeadUnitAdvisor.overallDb(OctaveRta.analyzeCapture(late, rate)), 0.3)
    }

    @Test
    fun aShortCaptureIsStillAnalysed() {
        val tone = DoubleArray(1_000) { sin(2 * kotlin.math.PI * 1000.0 * it / rate) }
        assertEquals(1000.0, OctaveRta.analyzeCapture(tone, rate).maxBy { it.db }.centerHz)
    }
}
