package dev.is300h.obd.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import dev.is300h.obd.audio.V10Synth
import kotlin.concurrent.thread

/**
 * Low-latency mono playback of [V10Synth]. The synth itself lives in shared
 * so the same math is unit-tested and used for the offline demo render.
 */
class EngineSoundPlayer {
    private val sampleRate = 48_000
    private val synth = V10Synth(sampleRate)
    private val lock = Any()

    @Volatile private var running = false
    @Volatile private var rpm = 0f
    @Volatile private var load = 0.2f
    @Volatile private var volume = 0.55f
    @Volatile private var audible = false
    private var worker: Thread? = null

    fun update(rpm: Float, load: Float, volume: Float, audible: Boolean) {
        this.rpm = rpm
        this.load = load
        this.volume = volume
        this.audible = audible
    }

    fun start() {
        synchronized(lock) {
            if (running) return
            running = true
            worker = thread(name = "v10-engine-sound", isDaemon = true) { loop() }
        }
    }

    fun stop() {
        synchronized(lock) {
            if (!running && worker == null) return
            running = false
            worker?.join(400)
            worker = null
        }
    }

    private fun loop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(sampleRate / 50)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(minBuf)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        val frames = (minBuf / 2).coerceIn(256, 1_024)
        val buf = ShortArray(frames)
        var stalls = 0
        try {
            track.play()
            while (running) {
                synth.setTarget(rpm, load, volume, audible)
                synth.renderInto(buf, frames)
                var offset = 0
                while (offset < frames && running) {
                    val wrote = track.write(buf, offset, frames - offset)
                    if (wrote <= 0) {
                        stalls++
                        if (stalls > 40) return
                        break
                    }
                    stalls = 0
                    offset += wrote
                }
            }
        } finally {
            runCatching { track.pause() }
            runCatching { track.flush() }
            track.release()
        }
    }
}
