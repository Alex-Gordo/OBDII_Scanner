package dev.is300h.obd.audio

import android.content.Context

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
    fun open(sampleRate: Int = 48_000): CaptureSession = CaptureSession(context, sampleRate)
}
