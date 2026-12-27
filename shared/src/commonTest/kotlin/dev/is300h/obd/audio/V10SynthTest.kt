package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class V10SynthTest {
    @Test
    fun firingFrequencyIsFiveCombustionsPerRevolution() {
        assertEquals(0.0, V10Synth.firingHz(0f))
        assertEquals(75.0, V10Synth.firingHz(900f))
        assertEquals(250.0, V10Synth.firingHz(3_000f))
        assertEquals(500.0, V10Synth.firingHz(6_000f))
    }

    @Test
    fun evenCylinderSpacingCoversOneCycle() {
        val marks = (0 until V10Synth.CYLINDERS).map { it / 10.0 }
        assertEquals(10, marks.size)
        assertEquals(0.1, marks[1] - marks[0], 1e-9)
    }

    @Test
    fun phaseWrapDetectsAFiringAcrossTheCycleBoundary() {
        assertTrue(V10Synth.crossed(0.98, 0.02, 0.0))
        assertTrue(V10Synth.crossed(0.10, 0.12, 0.11))
        assertFalse(V10Synth.crossed(0.10, 0.12, 0.40))
    }

    @Test
    fun idleIsSilentInEvAndAudibleWhenTheEngineTurns() {
        val synth = V10Synth(sampleRate = 16_000)
        synth.setTarget(0f, 0.1f, 1f, audible = true)
        val silent = rms(synth.render(4_000))
        synth.setTarget(3_000f, 0.6f, 1f, audible = true)
        // Let the RPM slew settle before measuring.
        synth.render(8_000)
        val running = rms(synth.render(4_000))
        assertTrue(silent < 0.01f, "EV / stopped engine should be silent, rms=$silent")
        assertTrue(running > 0.04f, "running V10 should be audible, rms=$running")
    }

    @Test
    fun rpmSlewDoesNotJumpInOneSample() {
        val synth = V10Synth(sampleRate = 48_000)
        synth.setTarget(1_000f, 0.4f, 1f, audible = true)
        synth.render(4_800)
        val before = synth.rpmSmooth
        synth.setTarget(4_000f, 0.4f, 1f, audible = true)
        synth.render(1)
        val after = synth.rpmSmooth
        assertTrue(after > before, "slew should move toward the new target")
        assertTrue(after < before + 80f, "one sample must not jump the tach, was $before -> $after")
        synth.render(48_000)
        assertTrue(abs(synth.rpmSmooth - 4_000f) < 30f, "slew should settle, was ${synth.rpmSmooth}")
    }

    @Test
    fun pitchPeriodShortensAsRpmRises() {
        val low = settled(1_800f)
        val high = settled(3_600f)
        val lowLag = bestLag(low, 16_000)
        val highLag = bestLag(high, 16_000)
        assertTrue(lowLag > highLag * 1.4f, "higher RPM should shorten the period, lags $lowLag vs $highLag")
        val expectedHigh = 16_000f / V10Synth.firingHz(3_600f).toFloat()
        assertTrue(abs(highLag - expectedHigh) < expectedHigh * 0.35f, "3,600 rpm period should sit near the firing frequency, lag=$highLag expected~$expectedHigh")
    }

    @Test
    fun limiterChattersAtRedline() {
        val synth = V10Synth(sampleRate = 16_000)
        synth.setTarget(6_400f, 0.9f, 1f, audible = true)
        synth.render(16_000)
        assertTrue(synth.limiterHits > 4, "redline should bounce the limiter, hits=${synth.limiterHits}")
    }

    @Test
    fun decelCrackleFiresWhenRpmFallsUnderLightLoad() {
        val synth = V10Synth(sampleRate = 16_000, seed = 3)
        synth.setTarget(4_200f, 0.15f, 1f, audible = true)
        synth.render(8_000)
        val before = synth.crackleCount
        synth.setTarget(1_600f, 0.08f, 1f, audible = true)
        synth.render(16_000)
        assertTrue(synth.crackleCount > before, "lift-off should crackle, count=${synth.crackleCount}")
    }

    @Test
    fun parkedOnlyMutesWhileMovingUnlessTheDriverOptsIn() {
        assertFalse(EngineSoundPolicy.shouldPlay(false, 0f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 0f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertFalse(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = true, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(false, 0f, parkedOnly = true, allowDriving = false, demoRev = true))
        assertFalse(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = false, demoRev = true))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = false, allowDriving = true, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = true, demoRev = true))
    }

    @Test
    fun parkedOnlyStaysMutedWhenTheSpeedIsUnknown() {
        assertFalse(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = true, allowDriving = false, demoRev = false))
        assertFalse(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = true, allowDriving = false, demoRev = true))
        assertTrue(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = false, allowDriving = true, demoRev = false))
    }

    @Test
    fun virtualEngineMapsSpeedOnlyWhenTheRealEngineIsOff() {
        assertEquals(0f, EngineSoundPolicy.synthRpm(0f, 40f, 12f, virtualEngine = false))
        assertEquals(2_400f, EngineSoundPolicy.synthRpm(2_400f, 40f, 12f, virtualEngine = true))
        val mapped = EngineSoundPolicy.synthRpm(0f, 40f, 12f, virtualEngine = true)
        assertTrue(mapped > 1_500f, "virtual engine should rise with speed, was $mapped")
        assertEquals(0f, EngineSoundPolicy.synthRpm(0f, 0f, 0f, virtualEngine = true))
    }

    @Test
    fun loadPrefersThrottleThenEngineLoad() {
        assertEquals(0.4f, EngineSoundPolicy.load(40f, 80f, 20f))
        assertEquals(0.8f, EngineSoundPolicy.load(null, 80f, 20f))
        assertEquals(0.5f, EngineSoundPolicy.load(null, null, 20f))
    }

    private fun settled(rpm: Float): ShortArray {
        val synth = V10Synth(sampleRate = 16_000, seed = 4)
        synth.setTarget(rpm, 0.55f, 1f, audible = true)
        synth.render(8_000)
        return synth.render(4_000)
    }

    private fun bestLag(samples: ShortArray, sampleRate: Int): Float {
        val minLag = (sampleRate / 700.0).toInt().coerceAtLeast(8)
        val maxLag = (sampleRate / 40.0).toInt()
        var best = minLag
        var bestScore = Double.NEGATIVE_INFINITY
        for (lag in minLag..maxLag) {
            var sum = 0.0
            var n = 0
            var i = 0
            while (i + lag < samples.size) {
                sum += samples[i].toDouble() * samples[i + lag]
                n++
                i += 2
            }
            val score = sum / n
            if (score > bestScore) {
                bestScore = score
                best = lag
            }
        }
        return best.toFloat()
    }

    private fun rms(samples: ShortArray): Float {
        var sum = 0.0
        for (s in samples) {
            val v = s / 32768.0
            sum += v * v
        }
        return sqrt(sum / samples.size).toFloat()
    }
}
