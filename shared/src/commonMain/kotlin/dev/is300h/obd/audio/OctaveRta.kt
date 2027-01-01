package dev.is300h.obd.audio

data class RtaBand(val centerHz: Double, val db: Double)

/**
 * 1/3-octave RTA from an FFT magnitude spectrum.
 * Band edges are center / 2^(1/6) and center * 2^(1/6).
 */
object OctaveRta {
    val CENTERS_HZ: DoubleArray = doubleArrayOf(
        25.0, 31.5, 40.0, 50.0, 63.0, 80.0, 100.0, 125.0, 160.0, 200.0,
        250.0, 315.0, 400.0, 500.0, 630.0, 800.0, 1000.0, 1250.0, 1600.0, 2000.0,
        2500.0, 3150.0, 4000.0, 5000.0, 6300.0, 8000.0, 10000.0, 12500.0, 16000.0,
    )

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

    fun fitPowerOfTwo(samples: DoubleArray, size: Int): DoubleArray {
        val out = DoubleArray(size)
        val n = minOf(size, samples.size)
        samples.copyInto(out, 0, samples.size - n, samples.size)
        return out
    }
}
