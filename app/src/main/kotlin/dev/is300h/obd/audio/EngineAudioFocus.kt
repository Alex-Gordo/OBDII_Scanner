package dev.is300h.obd.audio

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler

/** Media audio focus: a duckable prompt lowers the engine sound, a call pauses it. */
internal class EngineAudioFocus(
    private val audioManager: AudioManager,
    private val handler: Handler,
    private val onChange: () -> Unit,
) {
    private enum class Focus(val gain: Float) { FULL(1f), DUCKED(0.25f), PAUSED(0f) }

    @Volatile private var focus = Focus.FULL
    private var request: AudioFocusRequest? = null

    val gain: Float get() = focus.gain
    val paused: Boolean get() = focus == Focus.PAUSED
    val ducked: Boolean get() = focus == Focus.DUCKED

    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> focus = Focus.PAUSED
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> focus = Focus.DUCKED
            AudioManager.AUDIOFOCUS_GAIN -> focus = Focus.FULL
        }
        onChange()
    }

    fun request() {
        val next = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(MEDIA)
            .setOnAudioFocusChangeListener(listener, handler)
            .setWillPauseWhenDucked(false)
            .setAcceptsDelayedFocusGain(true)
            .build()
        request = next
        if (audioManager.requestAudioFocus(next) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) focus = Focus.PAUSED
    }

    fun abandon() {
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        request = null
        focus = Focus.FULL
    }

    companion object {
        /** Media, so Android routes the stream to a connected A2DP head unit. */
        val MEDIA: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
}
