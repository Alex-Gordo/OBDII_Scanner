package dev.is300h.obd.audio

import kotlin.math.abs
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
}
