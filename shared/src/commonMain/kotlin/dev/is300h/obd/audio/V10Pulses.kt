package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/** One short exhaust pulse per cylinder firing, slightly detuned and uneven. */
internal class V10Pulses(private val rng: Random) {
    private val firePhase = FloatArray(V10Synth.CYLINDERS) { cylinder ->
        val base = cylinder / V10Synth.CYLINDERS.toFloat()
        val uneven = if (cylinder % 2 == 0) 0.011f else -0.007f
        (base + uneven + 1f) % 1f
    }
    private val env = FloatArray(V10Synth.CYLINDERS)
    private val phase = DoubleArray(V10Synth.CYLINDERS)
    private val detune = DoubleArray(V10Synth.CYLINDERS) { 1.0 + (it - 4.5) * 0.012 }
    private var noise = 0f

    /** Start a pulse for every cylinder that fires between two points of the 720° cycle. */
    fun fire(prevCycle: Double, cycle: Double, load: Float) {
        for (c in env.indices) {
            if (V10Synth.crossed(prevCycle, cycle, firePhase[c].toDouble())) env[c] = 0.55f + 0.45f * load
        }
    }

    fun next(dt: Double, rpm: Float, load: Float): Float {
        var sum = 0f
        val decay = exp(-dt / (0.010 + 0.006 * (1.0 - load))).toFloat()
        val fireHz = V10Synth.firingHz(rpm).coerceAtLeast(40.0)
        for (c in env.indices) {
            if (env[c] < 0.0008f) {
                env[c] = 0f
                continue
            }
            // Exhaust pulse pitch follows the firing fundamental so the note climbs with RPM.
            phase[c] += 2.0 * PI * fireHz * detune[c] * dt
            noise = noise * 0.6f + (rng.nextFloat() * 2f - 1f) * 0.4f
            sum += env[c] * (sin(phase[c]).toFloat() + 0.28f * noise)
            env[c] *= decay
        }
        return sum
    }
}
