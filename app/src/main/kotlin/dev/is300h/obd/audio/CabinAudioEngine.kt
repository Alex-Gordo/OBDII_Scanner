package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import dev.is300h.obd.audio.ChannelMode
import dev.is300h.obd.audio.SignalGen
import kotlin.math.max

/**
 * Plays a test signal through the media output and records the phone mic.
 * Prefers UNPROCESSED and turns off AGC / NS / AEC when the device allows it.
 * Phone mics are uncalibrated; results are relative, not SPL.
 */
class CabinAudioEngine(private val context: Context) {
    fun measure(channels: ChannelMode, seconds: Double = 3.0, sampleRate: Int = 48_000): ShortArray {
        val frames = (seconds * sampleRate).toInt()
        return playAndRecord(SignalGen.pinkNoise(frames, sampleRate, channels), sampleRate)
    }

    /** Play an interleaved stereo buffer and return the mono mic capture. */
    fun playAndRecord(
        playback: ShortArray,
        sampleRate: Int = 48_000,
        recordTailSeconds: Double = 0.0,
    ): ShortArray {
        val session = open(sampleRate)
        try {
            return session.playAndRecord(playback, recordTailSeconds)
        } finally {
            session.close()
        }
    }

    /** Keep one track and recorder open across several play/record chunks. */
    fun open(sampleRate: Int = 48_000): CaptureSession = CaptureSession(sampleRate)

    inner class CaptureSession(private val sampleRate: Int) {
        private val record = openRecorder(sampleRate)
        private val track = openTrack(sampleRate)
        private val effects = disableProcessing(record.audioSessionId)
        private var started = false

        fun playAndRecord(playback: ShortArray, recordTailSeconds: Double = 0.0): ShortArray {
            val tail = (recordTailSeconds * sampleRate).toInt().coerceAtLeast(0)
            val frames = playback.size / 2 + tail
            val captured = ShortArray(frames)
            if (!started) {
                record.startRecording()
                track.play()
                started = true
            }
            var written = 0
            var read = 0
            var stalls = 0
            val playChunk = ShortArray(2048)
            val recChunk = ShortArray(1024)
            while (written < playback.size || read < frames) {
                var progressed = false
                if (written < playback.size) {
                    val n = minOf(playChunk.size, playback.size - written)
                    playback.copyInto(playChunk, 0, written, written + n)
                    val w = track.write(playChunk, 0, n)
                    if (w < 0) error("Audio playback failed ($w)")
                    if (w > 0) {
                        written += w
                        progressed = true
                    }
                }
                if (read < frames) {
                    val n = record.read(recChunk, 0, minOf(recChunk.size, frames - read))
                    if (n < 0) error("Microphone read failed ($n)")
                    if (n > 0) {
                        recChunk.copyInto(captured, read, 0, n)
                        read += n
                        progressed = true
                    }
                }
                if (!progressed) {
                    stalls++
                    if (stalls > 250) error("Audio capture stalled")
                    try {
                        Thread.sleep(8)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        error("Audio capture interrupted")
                    }
                } else {
                    stalls = 0
                }
            }
            return captured
        }

        fun close() {
            effects.forEach { it.release() }
            runCatching { track.stop() }
            track.release()
            runCatching { record.stop() }
            record.release()
        }
    }

    private fun openTrack(sampleRate: Int): AudioTrack {
        val min = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        return AudioTrack.Builder()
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
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build(),
            )
            .setBufferSizeInBytes(max(min, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun openRecorder(sampleRate: Int): AudioRecord {
        val min = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val source = preferredSource()
        val record = AudioRecord(
            source,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            max(min, 8192),
        )
        if (record.state != AudioRecord.STATE_INITIALIZED && source != MediaRecorder.AudioSource.MIC) {
            record.release()
            return AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                max(min, 8192),
            )
        }
        check(record.state == AudioRecord.STATE_INITIALIZED) { "Microphone failed to open" }
        return record
    }

    private fun preferredSource(): Int {
        val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val unprocessed = manager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
        return if (unprocessed == "true") {
            MediaRecorder.AudioSource.UNPROCESSED
        } else {
            MediaRecorder.AudioSource.VOICE_RECOGNITION
        }
    }

    private fun disableProcessing(sessionId: Int): List<android.media.audiofx.AudioEffect> {
        val effects = mutableListOf<android.media.audiofx.AudioEffect>()
        if (AutomaticGainControl.isAvailable()) {
            AutomaticGainControl.create(sessionId)?.also {
                it.enabled = false
                effects += it
            }
        }
        if (NoiseSuppressor.isAvailable()) {
            NoiseSuppressor.create(sessionId)?.also {
                it.enabled = false
                effects += it
            }
        }
        if (AcousticEchoCanceler.isAvailable()) {
            AcousticEchoCanceler.create(sessionId)?.also {
                it.enabled = false
                effects += it
            }
        }
        return effects
    }
}
