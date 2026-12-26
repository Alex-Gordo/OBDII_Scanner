package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class ChannelMode { BOTH, LEFT, RIGHT }

/**
 * Test signals for the guided loop. Playback is Android-only; generation stays
 * in commonMain so demo and unit tests share the same buffers.
 */
object SignalGen {
    fun pinkNoise(frames: Int, sampleRate: Int, channels: ChannelMode, seed: Int = 1): ShortArray {
        val rng = Random(seed)
        val out = ShortArray(frames * 2)
        // Paul Kellet economy pink filter.
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        for (i in 0 until frames) {
            val white = rng.nextDouble() * 2.0 - 1.0
            b0 = 0.99765 * b0 + white * 0.0990460
            b1 = 0.96300 * b1 + white * 0.2965164
            b2 = 0.57000 * b2 + white * 1.0526913
            val pink = (b0 + b1 + b2 + white * 0.1848) * 0.12
            val sample = (pink.coerceIn(-1.0, 1.0) * 24000).toInt().toShort()
            out[i * 2] = if (channels == ChannelMode.RIGHT) 0 else sample
            out[i * 2 + 1] = if (channels == ChannelMode.LEFT) 0 else sample
        }
        return out
    }

    fun logSweep(
        frames: Int,
        sampleRate: Int,
        startHz: Double = 20.0,
        endHz: Double = 16_000.0,
        channels: ChannelMode = ChannelMode.BOTH,
    ): ShortArray {
        val out = ShortArray(frames * 2)
        val duration = frames.toDouble() / sampleRate
        val k = ln(endHz / startHz)
        for (i in 0 until frames) {
            val t = i.toDouble() / sampleRate
            val phase = 2.0 * PI * startHz * duration / k * (kotlin.math.exp(t / duration * k) - 1.0)
            val sample = (sin(phase) * 18000).toInt().toShort()
            out[i * 2] = if (channels == ChannelMode.RIGHT) 0 else sample
            out[i * 2 + 1] = if (channels == ChannelMode.LEFT) 0 else sample
        }
        return out
    }

    fun sine(
        frames: Int,
        sampleRate: Int,
        hz: Double,
        channels: ChannelMode = ChannelMode.BOTH,
        amplitude: Double = 0.35,
    ): ShortArray {
        val out = ShortArray(frames * 2)
        val peak = (amplitude.coerceIn(0.0, 0.8) * 32767).toInt()
        for (i in 0 until frames) {
            val sample = (sin(2.0 * PI * hz * i / sampleRate) * peak).toInt().toShort()
            out[i * 2] = if (channels == ChannelMode.RIGHT) 0 else sample
            out[i * 2 + 1] = if (channels == ChannelMode.LEFT) 0 else sample
        }
        return out
    }

    /** Concatenate short mono-bass and polarity tones, with a brief gap between tones. */
    fun toneSequence(
        tonesHz: List<Double>,
        sampleRate: Int,
        toneSeconds: Double = 0.7,
        gapSeconds: Double = 0.15,
    ): ShortArray {
        val toneFrames = (toneSeconds * sampleRate).toInt()
        val gapFrames = (gapSeconds * sampleRate).toInt()
        val parts = tonesHz.map { sine(toneFrames, sampleRate, it) }
        val total = parts.sumOf { it.size } + gapFrames * 2 * (parts.size - 1).coerceAtLeast(0)
        val out = ShortArray(total)
        var offset = 0
        parts.forEachIndexed { index, part ->
            part.copyInto(out, offset)
            offset += part.size
            if (index != parts.lastIndex) offset += gapFrames * 2
        }
        return out
    }

    fun rms(samples: ShortArray, channel: Int = 0): Double {
        if (samples.isEmpty()) return 0.0
        var sum = 0.0
        var n = 0
        var i = channel
        while (i < samples.size) {
            val v = samples[i] / 32768.0
            sum += v * v
            n++
            i += 2
        }
        return if (n == 0) 0.0 else kotlin.math.sqrt(sum / n)
    }
}
