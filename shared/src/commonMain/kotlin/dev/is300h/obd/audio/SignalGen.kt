package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.sin

enum class ChannelMode { BOTH, LEFT, RIGHT }

/**
 * Test signals for the guided loop. Playback is Android-only; generation stays
 * in commonMain so demo and unit tests share the same buffers.
 */
object SignalGen {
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
            out.putFrame(i, sample, channels)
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

    private fun ShortArray.putFrame(frame: Int, sample: Short, channels: ChannelMode) {
        this[frame * 2] = if (channels == ChannelMode.RIGHT) 0 else sample
        this[frame * 2 + 1] = if (channels == ChannelMode.LEFT) 0 else sample
    }
}
