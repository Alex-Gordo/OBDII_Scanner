package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import kotlin.math.max

internal fun openTrack(sampleRate: Int): AudioTrack {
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

internal fun openRecorder(context: Context, sampleRate: Int): AudioRecord {
    val min = AudioRecord.getMinBufferSize(
        sampleRate,
        AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT,
    )
    val source = preferredSource(context)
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

private fun preferredSource(context: Context): Int {
    val manager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    val unprocessed = manager.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
    return if (unprocessed == "true") {
        MediaRecorder.AudioSource.UNPROCESSED
    } else {
        MediaRecorder.AudioSource.VOICE_RECOGNITION
    }
}

/** Turn off gain control, noise suppression, and echo cancelling where the phone allows it. */
internal fun disableProcessing(sessionId: Int): List<AudioEffect> = listOfNotNull(
    if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(sessionId) else null,
    if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(sessionId) else null,
    if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(sessionId) else null,
).onEach { it.enabled = false }
