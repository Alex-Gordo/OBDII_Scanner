package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * What the speakers and the room did to each [tone] in a recording. Every sweep that was played turns
 * into one short click at the moment its start reached the microphone.
 */
class SweepResponse(private val tone: SweepTone, recording: DoubleArray) {
    private val size = powerOfTwoFor(recording.size + tone.frames)
    private val re = DoubleArray(size)
    private val im = DoubleArray(size)

    init {
        recording.copyInto(re)
        Fft.transform(re, im)
        val toneRe = DoubleArray(size)
        val toneIm = DoubleArray(size)
        tone.samples.copyInto(toneRe)
        Fft.transform(toneRe, toneIm)
        for (i in 0 until size) {
            val power = toneRe[i] * toneRe[i] + toneIm[i] * toneIm[i]
            if (hz(i) < tone.fromHz || hz(i) > tone.toHz || power == 0.0) {
                re[i] = 0.0
                im[i] = 0.0
            } else {
                val r = (re[i] * toneRe[i] + im[i] * toneIm[i]) / power
                im[i] = (im[i] * toneRe[i] - re[i] * toneIm[i]) / power
                re[i] = r
            }
        }
    }

    private val clicks: DoubleArray by lazy {
        // The inverse transform, by way of the conjugate.
        val r = re.copyOf()
        Fft.transform(r, DoubleArray(size) { -im[it] })
        DoubleArray(size) { r[it] / size }
    }

    /** How loud the clicks are over time between [lowHz] and [highHz], without their fast swings. */
    fun envelope(lowHz: Double, highHz: Double): DoubleArray {
        val r = DoubleArray(size)
        val m = DoubleArray(size)
        for (i in 1 until size / 2) {
            if (hz(i) < lowHz || hz(i) > highHz) continue
            r[i] = 2.0 * re[i]
            m[i] = -2.0 * im[i]
        }
        Fft.transform(r, m)
        return DoubleArray(size) { sqrt(r[it] * r[it] + m[it] * m[it]) / size }
    }

    /** Power per frequency of the response from frame [from] on, for [seconds]. */
    fun spectrum(from: Int, seconds: Double): ResponseSpectrum {
        val length = (seconds * tone.rate).toInt()
        val n = powerOfTwoFor(maxOf(length, MIN_SPECTRUM))
        val r = DoubleArray(n)
        val fadeFrom = length * 3 / 4
        for (i in 0 until length) {
            val at = from + i
            if (at !in clicks.indices) continue
            val fade = if (i < fadeFrom) 1.0 else 0.5 * (1.0 + cos(PI * (i - fadeFrom) / (length - fadeFrom)))
            r[i] = clicks[at] * fade
        }
        val m = DoubleArray(n)
        Fft.transform(r, m)
        return ResponseSpectrum(DoubleArray(n / 2 + 1) { r[it] * r[it] + m[it] * m[it] }, tone.rate.toDouble() / n)
    }

    private fun hz(bin: Int): Double = minOf(bin, size - bin).toDouble() * tone.rate / size

    private companion object {
        const val MIN_SPECTRUM = 16_384

        fun powerOfTwoFor(length: Int): Int {
            var n = 1
            while (n < length) n *= 2
            return n
        }
    }
}

class ResponseSpectrum(private val power: DoubleArray, private val binHz: Double) {
    /** Mean power between two frequencies. Perfect speakers give the same number everywhere. */
    fun mean(lowHz: Double, highHz: Double): Double {
        val first = (lowHz / binHz).toInt().coerceIn(1, power.lastIndex)
        val last = (highHz / binHz).toInt().coerceIn(first, power.lastIndex)
        var sum = 0.0
        for (i in first..last) sum += power[i]
        return sum / (last - first + 1)
    }

    /** One number for each 1/3-octave band of [OctaveRta]. */
    fun bands(): DoubleArray = DoubleArray(OctaveRta.CENTERS_HZ.size) {
        val center = OctaveRta.CENTERS_HZ[it]
        mean(center / 2.0.pow(1.0 / 6.0), center * 2.0.pow(1.0 / 6.0))
    }
}
