package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioRecord
import android.media.AudioTimestamp
import kotlinx.coroutines.CancellationException

/** One open track and recorder, reused across play/record chunks. */
class CaptureSession internal constructor(private val context: Context, private val sampleRate: Int) {
    private val record = openRecorder(context, sampleRate)
    private val track = openTrack(sampleRate)
    private val effects = disableProcessing(record.audioSessionId)
    private var started = false
    private val playedAt = AudioTimestamp()
    private val recordedAt = AudioTimestamp()

    /**
     * Where in the recording the first frame would be if the speakers played it exactly when the phone says so.
     * Null when this phone does not tell. Anything later than this is a delay that the phone does not know about.
     */
    var claimedStart: Double? = null
        private set

    /** Where the sound went. Null until something has played. */
    internal var route: EngineAudioRoute? = null
        private set

    /** True when the phone played the sound on its own speaker. */
    var onPhoneSpeaker = false
        private set

    fun playAndRecord(playback: ShortArray, recordTailSeconds: Double = 0.0, running: () -> Boolean = { true }): ShortArray {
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
            if (!running()) throw CancellationException("Stopped")
            if (claimedStart == null && written > playback.size / 2 && written < playback.size) lookAtClocks()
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

    private fun lookAtClocks() {
        val device = track.routedDevice
        route = AudioOutputs.route(context, device)
        onPhoneSpeaker = device?.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
        if (!track.getTimestamp(playedAt) || playedAt.framePosition <= 0) return
        if (record.getTimestamp(recordedAt, AudioTimestamp.TIMEBASE_MONOTONIC) != AudioRecord.SUCCESS) return
        val apart = (playedAt.nanoTime - recordedAt.nanoTime) * sampleRate / 1e9
        claimedStart = recordedAt.framePosition + apart - playedAt.framePosition
    }

    fun close() {
        effects.forEach { it.release() }
        runCatching { track.stop() }
        track.release()
        runCatching { record.stop() }
        record.release()
    }
}
