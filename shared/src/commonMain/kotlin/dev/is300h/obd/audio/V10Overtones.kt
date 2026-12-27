package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** The parts of [V10Synth] that sit on top of the exhaust pulses. */
internal class V10Overtones(private val rng: Random) {
    var crackleCount = 0
        private set
    private var howlPhase = 0.0
    private var howlPhase2 = 0.0
    private var crackleEnv = 0f

    fun harmonics(cycle: Double, load: Float): Float {
        var sum = 0f
        val bright = 0.35f + 0.65f * load
        for (h in 1..10) {
            val amp = bright / (h * (1.15f + 0.08f * h))
            // One cycle is 720° and holds 10 firings, so harmonic h advances 10*h turns.
            sum += amp * sin(2.0 * PI * 10.0 * h * cycle).toFloat()
        }
        return sum
    }

    fun intakeHowl(dt: Double, rpm: Float, load: Float): Float {
        val hz = 220.0 + rpm * 0.11
        howlPhase += 2.0 * PI * hz * dt
        howlPhase2 += 2.0 * PI * hz * 1.5 * dt
        val gain = (rpm / 6_000f).coerceIn(0f, 1f) * (0.08f + 0.22f * load)
        return gain * (sin(howlPhase).toFloat() * 0.65f + sin(howlPhase2).toFloat() * 0.35f)
    }

    /** Pops while the revs fall with the throttle closed. */
    fun crackle(dt: Double, sampleRate: Int, falling: Boolean): Float {
        if (falling && rng.nextFloat() < 16f / sampleRate) {
            crackleEnv = 0.7f + rng.nextFloat() * 0.3f
            crackleCount++
        }
        if (crackleEnv <= 0.001f) return 0f
        val sample = crackleEnv * (rng.nextFloat() * 2f - 1f)
        crackleEnv *= exp(-dt / 0.012).toFloat()
        return sample
    }
}
