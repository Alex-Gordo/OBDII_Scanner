package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioManager

/** A recording of the sweeps, and what the phone said about where and when it played them. */
internal class SweepCapture(
    val pcm: ShortArray,
    /** See [CaptureSession.claimedStart]. */
    val claimedStart: Double?,
    val bluetoothOutput: String?,
    val onPhoneSpeaker: Boolean,
)

/**
 * Plays a test signal through the media output and records the phone mic.
 * Prefers UNPROCESSED and turns off AGC / NS / AEC when the device allows it.
 * Phone mics are uncalibrated; results are relative, not SPL.
 */
class CabinAudioEngine(private val context: Context) {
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

    /** Music and the engine sound pause meanwhile, because they would spoil the recording. */
    internal fun captureSweep(signal: ShortArray, running: () -> Boolean): SweepCapture = alone {
        val session = open(SpeakerSweep.RATE)
        try {
            val pcm = session.playAndRecord(signal, SpeakerSweep.TAIL_SECONDS, running)
            val route = session.route
            SweepCapture(pcm, session.claimedStart, route?.label?.takeIf { route.bluetooth }, session.onPhoneSpeaker)
        } finally {
            session.close()
        }
    }

    private fun <T> alone(block: () -> T): T {
        val manager = context.getSystemService(AudioManager::class.java)
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
            .setAudioAttributes(EngineAudioFocus.MEDIA).build()
        manager.requestAudioFocus(request)
        try {
            return block()
        } finally {
            manager.abandonAudioFocusRequest(request)
        }
    }

    /** Keep one track and recorder open across several play/record chunks. */
    fun open(sampleRate: Int = 48_000): CaptureSession = CaptureSession(context, sampleRate)
}
