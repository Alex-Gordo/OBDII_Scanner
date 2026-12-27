package dev.is300h.obd.audio

import kotlin.math.log10
import kotlin.math.pow
import kotlin.math.sqrt

data class RtaBand(val centerHz: Double, val db: Double)

/**
 * 1/3-octave RTA from an FFT magnitude spectrum.
 * Band edges are center / 2^(1/6) and center * 2^(1/6).
 */
object OctaveRta {
    private const val BLOCK = 8192

    val CENTERS_HZ: DoubleArray = doubleArrayOf(
        25.0, 31.5, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0,
        250.0, 315.0, 400.0, 500.0, 630.0, 800.0, 1000.0, 1250.0, 1600.0, 2000.0,
        2500.0, 3150.0, 4000.0, 5000.0, 6300.0, 8000.0, 10000.0, 12500.0, 16000.0,
    )

    fun analyze(samples: DoubleArray, sampleRate: Int): List<RtaBand> =
        bandsFromMagnitudes(Fft.magnitudeSpectrum(samples), sampleRate)

    /**
     * Average the whole capture in overlapping blocks. Noise in a single block is off by several dB
     * in the bass bands. The start is skipped, because sound takes a moment to reach the mic.
     */
    fun analyzeCapture(samples: DoubleArray, sampleRate: Int): List<RtaBand> {
        val skipped = sampleRate / 2
        val from = if (samples.size >= skipped + BLOCK) skipped else 0
        val starts = (from..samples.size - BLOCK step BLOCK / 2).toList()
        if (starts.isEmpty()) return analyze(fitPowerOfTwo(samples), sampleRate)
        val power = DoubleArray(BLOCK / 2 + 1)
        starts.forEach { start ->
            Fft.magnitudeSpectrum(samples.copyOfRange(start, start + BLOCK))
                .forEachIndexed { i, mag -> power[i] += mag * mag / starts.size }
        }
        return bandsFromMagnitudes(DoubleArray(power.size) { sqrt(power[it]) }, sampleRate)
    }

    /** Total power of each band, so that pink noise reads the same in every band. */
    fun bandsFromMagnitudes(mags: DoubleArray, sampleRate: Int): List<RtaBand> {
        val n = (mags.size - 1) * 2
        val binHz = sampleRate.toDouble() / n
        return CENTERS_HZ.map { center ->
            val low = center / 2.0.pow(1.0 / 6.0)
            val high = center * 2.0.pow(1.0 / 6.0)
            val bins = (1 until mags.size).filter { it * binHz >= low && it * binHz < high }
            // The mean times the exact band width: narrow bands hold too few bins to just add them up.
            val power = if (bins.isEmpty()) 0.0 else bins.map { mags[it] * mags[it] }.average() * (high - low) / binHz
            RtaBand(center, if (power <= 1e-20) -120.0 else 10.0 * log10(power))
        }
    }

    /** Align a curve so the 500–2000 Hz average sits at 0 dB. */
    fun normalizeMidband(bands: List<RtaBand>): List<RtaBand> {
        val mid = bands.filter { it.centerHz in 500.0..2000.0 }
        if (mid.isEmpty()) return bands
        val mean = mid.map { it.db }.average()
        return bands.map { it.copy(db = it.db - mean) }
    }

    fun smooth(bands: List<RtaBand>, radius: Int = 1): List<RtaBand> {
        if (bands.isEmpty() || radius <= 0) return bands
        return bands.mapIndexed { index, band ->
            val from = (index - radius).coerceAtLeast(0)
            val to = (index + radius).coerceAtMost(bands.lastIndex)
            val avg = bands.subList(from, to + 1).map { it.db }.average()
            band.copy(db = avg)
        }
    }

    fun fitPowerOfTwo(samples: DoubleArray, size: Int = BLOCK): DoubleArray {
        val out = DoubleArray(size)
        val n = minOf(size, samples.size)
        samples.copyInto(out, 0, samples.size - n, samples.size)
        return out
    }
}
