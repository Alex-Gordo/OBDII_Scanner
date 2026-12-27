package dev.is300h.obd.audio

/** First window whose energy rises above the leading noise floor. */
internal fun toneOnset(pcm: ShortArray, sampleRate: Int): Int {
    if (pcm.isEmpty() || sampleRate <= 0) return 0
    val win = (sampleRate / 100).coerceAtLeast(32)
    val windows = pcm.size / win
    if (windows < 3) return 0
    val energy = DoubleArray(windows) { index ->
        var sum = 0.0
        val start = index * win
        for (i in start until start + win) {
            val v = pcm[i] / 32768.0
            sum += v * v
        }
        sum / win
    }
    val lead = energy.take(minOf(8, windows)).sorted()
    val floor = lead[lead.size / 2].coerceAtLeast(1e-8)
    val threshold = floor * 8.0
    val hit = energy.indexOfFirst { it > threshold && it > 1e-5 }
    return if (hit <= 0) 0 else hit * win
}
