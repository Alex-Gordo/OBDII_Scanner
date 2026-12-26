package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * In-place radix-2 FFT. Pure Kotlin so the RTA can run in commonMain.
 * [n] must be a power of two.
 */
object Fft {
    fun isPowerOfTwo(n: Int): Boolean = n > 0 && (n and (n - 1)) == 0

    fun transform(real: DoubleArray, imag: DoubleArray) {
        val n = real.size
        require(n == imag.size && isPowerOfTwo(n)) { "FFT length must be a power of two" }
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]; real[i] = real[j]; real[j] = tr
                val ti = imag[i]; imag[i] = imag[j]; imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val half = len / 2
            val angle = -2.0 * PI / len
            val wLenR = cos(angle)
            val wLenI = sin(angle)
            var i = 0
            while (i < n) {
                var wr = 1.0
                var wi = 0.0
                for (k in 0 until half) {
                    val even = i + k
                    val odd = even + half
                    val tr = wr * real[odd] - wi * imag[odd]
                    val ti = wr * imag[odd] + wi * real[odd]
                    real[odd] = real[even] - tr
                    imag[odd] = imag[even] - ti
                    real[even] += tr
                    imag[even] += ti
                    val nextWr = wr * wLenR - wi * wLenI
                    wi = wr * wLenI + wi * wLenR
                    wr = nextWr
                }
                i += len
            }
            len = len shl 1
        }
    }

    /** Hann-windowed magnitude spectrum, bins 0..n/2. */
    fun magnitudeSpectrum(samples: DoubleArray): DoubleArray {
        val n = samples.size
        require(isPowerOfTwo(n)) { "Sample count must be a power of two" }
        val real = DoubleArray(n)
        val imag = DoubleArray(n)
        for (i in 0 until n) {
            val hann = 0.5 * (1.0 - cos(2.0 * PI * i / (n - 1).coerceAtLeast(1)))
            real[i] = samples[i] * hann
        }
        transform(real, imag)
        val mags = DoubleArray(n / 2 + 1)
        for (i in mags.indices) {
            mags[i] = sqrt(real[i] * real[i] + imag[i] * imag[i]) / n
        }
        return mags
    }
}
