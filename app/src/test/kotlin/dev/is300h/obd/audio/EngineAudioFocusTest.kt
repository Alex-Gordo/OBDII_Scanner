package dev.is300h.obd.audio

import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.runtime.runFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** A pause of the engine sound ends as soon as it can. */
@RunWith(RobolectricTestRunner::class)
class EngineAudioFocusTest {
    private val manager = ApplicationProvider.getApplicationContext<Context>().getSystemService(AudioManager::class.java)
    private val phone = shadowOf(manager)
    private val focus = EngineAudioFocus(manager, Handler(Looper.getMainLooper())) {}

    private fun tell(change: Int) = phone.lastAudioFocusRequest.listener.onAudioFocusChange(change)

    @Test
    fun aRefusalIsAskedAgainUntilItIsGranted() {
        phone.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        focus.request()
        assertTrue(focus.paused)
        phone.setNextFocusRequestResponse(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        focus.retryIfRefused()
        assertTrue("not every moment", focus.paused)
        runFor(2_100)
        focus.retryIfRefused()
        assertFalse(focus.paused)
    }

    @Test
    fun anotherAppKeepsTheSoundUntilItIsTakenBack() {
        focus.request()
        tell(AudioManager.AUDIOFOCUS_LOSS)
        runFor(10_000)
        focus.retryIfRefused()
        assertTrue("music must not be cut off by itself", focus.paused)
        focus.request()
        assertFalse(focus.paused)
    }

    @Test
    fun aCallEndsByItself() {
        focus.request()
        tell(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(0f, focus.gain)
        tell(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(1f, focus.gain)
    }

    @Test
    fun aFailedOutputIsOpenedAgain() {
        var opened = 0
        var played: Int? = null
        keepOpen({ played == null }, open = { (++opened).takeIf { it > 1 } }, pauseMs = 1L) { if (it == 2) error("broke") else played = it }
        assertEquals(3, played)
    }
}
