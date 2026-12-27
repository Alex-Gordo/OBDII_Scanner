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
    private val pulses = V10Pulses(rng)
    private val overtones = V10Overtones(rng)
    private val limiter = RevLimiter()
    private val revDrop = RevDrop(sampleRate)

    var rpmSmooth: Float = 0f
        private set
    val limiterHits: Int get() = limiter.hits
    val crackleCount: Int get() = overtones.crackleCount

    private var targetRpm = 0f
    private var load = 0.15f
    private var volume = 0.55f
    private var audible = false
    private var gain = 0f
    private var cycle = 0.0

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

            revDrop.track(rpmSmooth, load)
            val sample = voice(dt) * gain * volume
            val clipped = tanh(sample * 1.35).toFloat()
            out[i] = (clipped * 28_000f).toInt().coerceIn(-32_767, 32_767).toShort()
        }
    }

    private fun effectiveTarget(): Float =
        if (targetRpm < EngineSoundPolicy.EV_RPM) 0f else targetRpm

    private fun voice(dt: Double): Float {
        if (rpmSmooth < 200f && gain < 0.01f) return 0f

        val prev = cycle
        cycle = (cycle + rpmSmooth / 60.0 * 0.5 * dt) % 1.0

        val cut = limiter.cuts(dt, rpmSmooth)
        if (cut) rpmSmooth *= 0.9994f else pulses.fire(prev, cycle, load)
        val exhaust = pulses.next(dt, rpmSmooth, load)
        val harmonics = overtones.harmonics(cycle, load)
        val howl = overtones.intakeHowl(dt, rpmSmooth, load)
        val crackle = overtones.crackle(dt, sampleRate, revDrop.falling && rpmSmooth > 1_400f)
        val body = exhaust * 0.16f + harmonics * 0.34f + howl + crackle * 0.45f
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
