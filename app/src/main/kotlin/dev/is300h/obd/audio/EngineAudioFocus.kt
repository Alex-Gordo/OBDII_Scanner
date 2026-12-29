package dev.is300h.obd.audio

import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler
import android.os.SystemClock

/** Media audio focus: a duckable prompt lowers the engine sound, a call pauses it. */
internal class EngineAudioFocus(
    private val audioManager: AudioManager,
    private val handler: Handler,
    private val onChange: () -> Unit,
) {
    private enum class Focus(val gain: Float) { FULL(1f), DUCKED(0.25f), PAUSED(0f) }

    @Volatile private var focus = Focus.FULL
    @Volatile private var request: AudioFocusRequest? = null

    /** Android said no, for example during a call. Nobody tells us when that changes, so we have to ask again. */
    private var refusedAtMs: Long? = null

    val gain: Float get() = focus.gain
    val paused: Boolean get() = focus == Focus.PAUSED
    val ducked: Boolean get() = focus == Focus.DUCKED

    private val listener = AudioManager.OnAudioFocusChangeListener { change ->
        if (request == null) return@OnAudioFocusChangeListener
        when (change) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT,
            -> focus = Focus.PAUSED
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> focus = Focus.DUCKED
            AudioManager.AUDIOFOCUS_GAIN -> focus = Focus.FULL
        }
        onChange()
    }

    /** Also takes the focus back after another app took it for good, such as a music player. */
    @Synchronized
    fun request() {
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        val next = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(MEDIA)
            .setOnAudioFocusChangeListener(listener, handler)
            .setWillPauseWhenDucked(false)
            .setAcceptsDelayedFocusGain(true)
            .build()
        request = next
        val answer = audioManager.requestAudioFocus(next)
        focus = if (answer == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) Focus.FULL else Focus.PAUSED
        // A delayed request is answered by the listener.
        refusedAtMs = SystemClock.elapsedRealtime().takeIf { answer == AudioManager.AUDIOFOCUS_REQUEST_FAILED }
    }

    /** Call this now and then while playing. */
    @Synchronized
    fun retryIfRefused() {
        val refused = refusedAtMs ?: return
        if (SystemClock.elapsedRealtime() - refused >= RETRY_MS) request()
    }

    @Synchronized
    fun abandon() {
        refusedAtMs = null
        request?.let { audioManager.abandonAudioFocusRequest(it) }
        request = null
        focus = Focus.FULL
    }

    companion object {
        private const val RETRY_MS = 2_000L

        /** Media, so Android routes the stream to a connected A2DP head unit. */
        val MEDIA: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()
    }
}
