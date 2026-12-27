package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

/**
 * Lightweight procedural V10. Not a recording and not a physics sim.
 *
 * A 4-stroke ten-cylinder fires five times per crank revolution, so the
 * fundamental is rpm / 60 * 5. Each cylinder adds a short exhaust pulse;
 * a harmonic stack, intake howl, limiter chatter, and decel crackle sit on top.
 * RPM is slewed every sample so a stepped tach does not zipper.
 */
class V10Synth(
    private val sampleRate: Int = 48_000,
    seed: Int = 7,
) {
    private val rng = Random(seed)
    private val firePhase = FloatArray(CYLINDERS) { cylinder ->
        val base = cylinder / CYLINDERS.toFloat()
        val uneven = if (cylinder % 2 == 0) 0.011f else -0.007f
        (base + uneven + 1f) % 1f
    }
    private val pulseEnv = FloatArray(CYLINDERS)
    private val pulsePhase = DoubleArray(CYLINDERS)
    private val pulseDetune = DoubleArray(CYLINDERS) { 1.0 + (it - 4.5) * 0.012 }

    var rpmSmooth: Float = 0f
        private set
    var limiterHits: Int = 0
        private set
    var crackleCount: Int = 0
        private set

    private var targetRpm = 0f
    private var load = 0.15f
    private var volume = 0.55f
    private var audible = false
    private var gain = 0f
    private var cycle = 0.0
    private var howlPhase = 0.0
    private var howlPhase2 = 0.0
    private var limiterPhase = 0.0
    private var limiterCut = false
    private var crackleEnv = 0f
    private var rpmAtWindow = 0f
    private var windowSamples = 0
    private var falling = false
    private var noise = 0f

    fun setTarget(rpm: Float, load: Float, volume: Float, audible: Boolean) {
        targetRpm = rpm.coerceIn(0f, 8_000f)
        this.load = load.coerceIn(0f, 1f)
        this.volume = volume.coerceIn(0f, 1f)
        this.audible = audible
    }

    fun render(frames: Int): ShortArray {
        val out = ShortArray(frames)
        renderInto(out, frames)
        return out
    }

    fun renderInto(out: ShortArray, frames: Int) {
        val dt = 1.0 / sampleRate
        val slew = (1.0 - exp(-dt / RPM_TAU)).toFloat()
        val gainSlew = (1.0 - exp(-dt / 0.02)).toFloat()
        for (i in 0 until frames) {
            rpmSmooth += (effectiveTarget() - rpmSmooth) * slew
            val want = if (audible && rpmSmooth >= EngineSoundPolicy.EV_RPM) 1f else 0f
            gain += (want - gain) * gainSlew

            windowSamples++
            if (windowSamples >= sampleRate / 40) {
                val dtWindow = windowSamples.toFloat() / sampleRate
                falling = (rpmSmooth - rpmAtWindow) / dtWindow < -700f && load < 0.28f
                rpmAtWindow = rpmSmooth
                windowSamples = 0
            }

            val sample = voice(dt) * gain * volume
            val clipped = tanh(sample * 1.35).toFloat()
            out[i] = (clipped * 28_000f).toInt().coerceIn(-32_767, 32_767).toShort()
        }
    }

    private fun effectiveTarget(): Float =
        if (targetRpm < EngineSoundPolicy.EV_RPM) 0f else targetRpm

    private fun voice(dt: Double): Float {
        if (rpmSmooth < 200f && gain < 0.01f) return 0f

        val revsPerSec = rpmSmooth / 60.0
        val prev = cycle
        cycle = (cycle + revsPerSec * 0.5 * dt) % 1.0

        val limiting = rpmSmooth >= EngineSoundPolicy.REDLINE - 40f
        var cut = false
        if (limiting) {
            limiterPhase += dt * 12.0
            cut = sin(limiterPhase * 2.0 * PI) > 0.15
            if (cut && !limiterCut) limiterHits++
            limiterCut = cut
            if (cut) rpmSmooth *= 0.9994f
        } else {
            limiterCut = false
        }

        if (!cut) {
            for (c in 0 until CYLINDERS) {
                if (crossed(prev, cycle, firePhase[c].toDouble())) {
                    pulseEnv[c] = 0.55f + 0.45f * load
                }
            }
        }

        var pulses = 0f
        val decay = exp(-dt / (0.010 + 0.006 * (1.0 - load))).toFloat()
        val fireHz = firingHz(rpmSmooth).coerceAtLeast(40.0)
        for (c in 0 until CYLINDERS) {
            if (pulseEnv[c] < 0.0008f) {
                pulseEnv[c] = 0f
                continue
            }
            // Exhaust pulse pitch follows the firing fundamental so the note climbs with RPM.
            pulsePhase[c] += 2.0 * PI * fireHz * pulseDetune[c] * dt
            noise = noise * 0.6f + (rng.nextFloat() * 2f - 1f) * 0.4f
            pulses += pulseEnv[c] * (sin(pulsePhase[c]).toFloat() + 0.28f * noise)
            pulseEnv[c] *= decay
        }

        var harmonics = 0f
        val bright = 0.35f + 0.65f * load
        for (h in 1..10) {
            val amp = bright / (h * (1.15f + 0.08f * h))
            // One cycle is 720° and holds 10 firings, so harmonic h advances 10*h turns.
            harmonics += amp * sin(2.0 * PI * 10.0 * h * cycle).toFloat()
        }

        val howlHz = 220.0 + rpmSmooth * 0.11
        howlPhase += 2.0 * PI * howlHz * dt
        howlPhase2 += 2.0 * PI * howlHz * 1.5 * dt
        val howlGain = (rpmSmooth / 6_000f).coerceIn(0f, 1f) * (0.08f + 0.22f * load)
        val howl = howlGain * (
            sin(howlPhase).toFloat() * 0.65f +
                sin(howlPhase2).toFloat() * 0.35f
            )

        if (falling && rpmSmooth > 1_400f && rng.nextFloat() < 16f / sampleRate) {
            crackleEnv = 0.7f + rng.nextFloat() * 0.3f
            crackleCount++
        }
        var crackle = 0f
        if (crackleEnv > 0.001f) {
            crackle = crackleEnv * (rng.nextFloat() * 2f - 1f)
            crackleEnv *= exp(-dt / 0.012).toFloat()
        }

        val body = pulses * 0.16f + harmonics * 0.34f + howl + crackle * 0.45f
        return if (cut) body * 0.18f else body
    }

    companion object {
        const val CYLINDERS = 10
        const val IDLE_RPM = 900f
        private const val RPM_TAU = 0.045

        /** 4-stroke V10: five combustion events per crank revolution. */
        fun firingHz(rpm: Float): Double = rpm / 60.0 * 5.0

        fun crossed(prev: Double, now: Double, mark: Double): Boolean {
            return if (now >= prev) mark > prev && mark <= now
            else mark > prev || mark <= now
        }
    }
}
