package dev.is300h.obd.audio

import kotlin.math.sqrt

internal fun settled(rpm: Float): ShortArray {
    val synth = V10Synth(sampleRate = 16_000, seed = 4)
    synth.setTarget(rpm, 0.55f, 1f, audible = true)
    synth.render(8_000)
    return synth.render(4_000)
}

internal fun bestLag(samples: ShortArray, sampleRate: Int): Float {
    val minLag = (sampleRate / 700.0).toInt().coerceAtLeast(8)
    val maxLag = (sampleRate / 40.0).toInt()
    var best = minLag
    var bestScore = Double.NEGATIVE_INFINITY
    for (lag in minLag..maxLag) {
        var sum = 0.0
        var n = 0
        var i = 0
        while (i + lag < samples.size) {
            sum += samples[i].toDouble() * samples[i + lag]
            n++
            i += 2
        }
        val score = sum / n
        if (score > bestScore) {
            bestScore = score
            best = lag
        }
    }
    return best.toFloat()
}

internal fun rms(samples: ShortArray): Float {
    var sum = 0.0
    for (s in samples) {
        val v = s / 32768.0
        sum += v * v
    }
    return sqrt(sum / samples.size).toFloat()
}
