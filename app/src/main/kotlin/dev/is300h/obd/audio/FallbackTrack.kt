package dev.is300h.obd.audio

import android.media.AudioFormat
import android.media.AudioRouting
import android.media.AudioTimestamp
import android.media.AudioTrack
import android.os.Handler

/** Low-latency mono output for [V10Synth], used when the native library cannot be loaded. */
internal class FallbackTrack private constructor(val track: AudioTrack, private val frames: Int) {
    private val buffer = ShortArray(frames)
    private val timestamp = AudioTimestamp()
    private var writtenFrames = 0L
    private var stalls = 0

    /** Render and write one buffer. False when the track has stopped taking data. */
    fun write(synth: V10Synth, running: () -> Boolean): Boolean {
        synth.renderInto(buffer, frames)
        var offset = 0
        while (offset < frames && running()) {
            val wrote = track.write(buffer, offset, frames - offset)
            if (wrote <= 0) return ++stalls <= MAX_STALLS
            stalls = 0
            offset += wrote
            writtenFrames += wrote
        }
        return true
    }

    fun latencyMs(): Float {
        if (track.getTimestamp(timestamp) && timestamp.framePosition >= 0L) {
            val elapsedNs = (System.nanoTime() - timestamp.nanoTime).coerceAtLeast(0L)
            val presented = timestamp.framePosition + elapsedNs * SAMPLE_RATE / 1_000_000_000L
            val measured = EngineSoundSync.latencyMs(writtenFrames, presented, SAMPLE_RATE)
            if (measured > 0f) return measured
        }
        val head = track.playbackHeadPosition.toLong() and 0xFFFF_FFFFL
        return EngineSoundSync.latencyMs(writtenFrames, head, SAMPLE_RATE)
    }

    /** Play while [body] writes, then release the track. */
    fun playWhile(handler: Handler, onRouting: () -> Unit, body: () -> Unit) {
        val listener = AudioRouting.OnRoutingChangedListener { onRouting() }
        try {
            track.addOnRoutingChangedListener(listener, handler)
            track.play()
            body()
        } finally {
            runCatching { track.removeOnRoutingChangedListener(listener) }
            silence()
            track.release()
        }
    }

    fun silence() {
        runCatching { track.pause() }
        runCatching { track.flush() }
    }

    companion object {
        const val SAMPLE_RATE = 48_000
        private const val MAX_STALLS = 40

        fun open(): FallbackTrack? {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(SAMPLE_RATE / 50)
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(EngineAudioFocus.MEDIA)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
                    .build()
            }.getOrNull() ?: return null
            return FallbackTrack(track, frames = (minBuf / 2).coerceIn(256, 1_024))
        }
    }
}
