package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Single-tone measurements from a phone-mic capture.
 * Levels and THD are relative. The phone mic is uncalibrated.
 */
object ToneAnalysis {
    fun goertzelPower(samples: DoubleArray, sampleRate: Int, hz: Double): Double {
        if (samples.isEmpty() || hz <= 0.0 || hz >= sampleRate / 2.0) return 0.0
        val omega = 2.0 * PI * hz / sampleRate
        val coeff = 2.0 * cos(omega)
        var s0 = 0.0
        var s1 = 0.0
        var s2 = 0.0
        for (sample in samples) {
            s0 = sample + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        val real = s1 - s2 * cos(omega)
        val imag = s2 * kotlin.math.sin(omega)
        return (real * real + imag * imag) / (samples.size * samples.size).toDouble()
    }

    fun levelDb(samples: DoubleArray, sampleRate: Int, hz: Double): Double {
        val power = goertzelPower(samples, sampleRate, hz)
        return if (power <= 1e-20) -120.0 else 10.0 * log10(power)
    }

    /**
     * Harmonic distortion relative to the fundamental.
     * Uses harmonics 2..[harmonics] that stay below Nyquist.
     */
    fun thd(samples: DoubleArray, sampleRate: Int, fundamentalHz: Double, harmonics: Int = 5): Double {
        val fundamental = goertzelPower(samples, sampleRate, fundamentalHz)
        if (fundamental <= 1e-20) return 0.0
        var harmonicPower = 0.0
        for (n in 2..harmonics) {
            val hz = fundamentalHz * n
            if (hz >= sampleRate / 2.0) break
            harmonicPower += goertzelPower(samples, sampleRate, hz)
        }
        return sqrt(harmonicPower / fundamental)
    }

    /**
     * Energy that is not the fundamental or its first harmonics, relative to
     * the fundamental. Used as a buzz/rattle hint during a low sine sweep.
     */
    fun nonHarmonicRatio(samples: DoubleArray, sampleRate: Int, fundamentalHz: Double): Double {
        val fitted = OctaveRta.fitPowerOfTwo(samples, 4096)
        val mags = Fft.magnitudeSpectrum(fitted)
        val binHz = sampleRate.toDouble() / ((mags.size - 1) * 2)
        var total = 0.0
        var harmonic = 0.0
        for (i in 1 until mags.size) {
            val freq = i * binHz
            if (freq < 15.0 || freq > 500.0) continue
            val power = mags[i] * mags[i]
            total += power
            if (nearHarmonic(freq, fundamentalHz)) harmonic += power
        }
        val residual = (total - harmonic).coerceAtLeast(0.0)
        val fund = goertzelPower(fitted, sampleRate, fundamentalHz).coerceAtLeast(1e-20)
        return residual / fund
    }

    fun pcmToDouble(pcm: ShortArray): DoubleArray = DoubleArray(pcm.size) { pcm[it] / 32768.0 }

    private fun nearHarmonic(freq: Double, fundamentalHz: Double): Boolean {
        if (fundamentalHz <= 0.0) return false
        for (n in 1..6) {
            val target = fundamentalHz * n
            if (target > 500.0) break
            if (kotlin.math.abs(freq - target) <= fundamentalHz * 0.08 + 4.0) return true
        }
        return false
    }
}
