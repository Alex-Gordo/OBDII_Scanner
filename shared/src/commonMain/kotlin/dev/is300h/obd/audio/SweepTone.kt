package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

/**
 * A sine that rises from [fromHz] to [toHz], each octave as long as the next (Farina's exponential sweep).
 * After [SweepResponse] has undone it, distortion stands apart from the sound itself.
 */
class SweepTone(
    val rate: Int = 48_000,
    seconds: Double = 1.8,
    val fromHz: Double = 20.0,
    val toHz: Double = 20_000.0,
) {
    val frames: Int = (seconds * rate).toInt()
    private val stretch = frames / ln(toHz / fromHz)

    val samples: DoubleArray by lazy {
        val fadeIn = rate / 25
        val fadeOut = rate / 200
        DoubleArray(frames) { i ->
            val fade = minOf(1.0, i.toDouble() / fadeIn, (frames - 1.0 - i) / fadeOut)
            fade * sin(2.0 * PI * fromHz / rate * stretch * (exp(i / stretch) - 1.0))
        }
    }

    /** How many frames before the sound itself its [harmonic] shows up in the response. */
    fun harmonicLead(harmonic: Int): Int = (stretch * ln(harmonic.toDouble())).toInt()
}
