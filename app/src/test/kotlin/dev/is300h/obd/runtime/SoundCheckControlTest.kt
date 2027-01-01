package dev.is300h.obd.runtime

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.audio.SpeakerDelay
import dev.is300h.obd.audio.SpeakerSweep
import dev.is300h.obd.audio.SweepCapture
import dev.is300h.obd.store.AndroidStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The whole speaker check, with a simulated car instead of the phone's speaker and microphone. */
@RunWith(RobolectricTestRunner::class)
class SoundCheckControlTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val store = AndroidStore(context)
    private val screen = MutableStateFlow(initialUiState(context, store))
    private val core = RuntimeCore(context, CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate), screen, store) { 5L }
    private val loudness = mutableListOf<Int>()

    /** What the car does at each try. The last one repeats. */
    private var gains = listOf(0.3)
    private var bluetooth: String? = "Lexus"
    private val control = SoundCheckControl(core, io = Dispatchers.Main.immediate) { signal, running ->
        if (!running()) throw CancellationException("Stopped")
        loudness += signal.max().toInt()
        SweepCapture(hear(signal, gains[minOf(loudness.size, gains.size) - 1]), 480.0, bluetooth, onPhoneSpeaker = bluetooth == null)
    }

    private val check get() = screen.value.soundCheck

    /** 200 ms late, the right side 2 ms later and half as loud. */
    private fun hear(signal: ShortArray, gain: Double): ShortArray {
        fun at(frame: Int, side: Int) = if (frame < 0 || frame >= signal.size / 2) 0 else signal[frame * 2 + side].toInt()
        return ShortArray(signal.size / 2 + (SpeakerSweep.TAIL_SECONDS * SpeakerSweep.RATE).toInt()) {
            (gain * (at(it - 9_600, 0) + 0.5 * at(it - 9_696, 1)) + it * 7_919L % 11 - 5).toInt().coerceIn(-32_768, 32_767).toShort()
        }
    }

    private fun run(positions: Int) {
        control.setPositions(positions)
        control.start()
        runFor(60_000)
        assertFalse(screen.value.audioBusy)
        assertFalse(check.running)
    }

    @Test
    fun oneTapMeasuresEveryPosition() {
        run(positions = 3)
        assertEquals(3, loudness.size)
        assertEquals("Done. Average of 3 positions.", check.status)
        val measured = screen.value.audioCurrent!!
        assertFalse(measured.demo)
        assertEquals(4, measured.balance?.balance)
        assertTrue(check.notes.any { it.value == "The right is 2.0 ms later" })
    }

    @Test
    fun theDelayIsKeptForThisBluetoothOutput() {
        run(positions = 1)
        // The phone claimed 10 ms, and it was heard after 200 ms.
        assertEquals(190f, screen.value.speakerDelay!!.ms, 0.5f)
        assertEquals("Lexus", AndroidStore(context).speakerDelay?.output)
        val playing = screen.value.copy(engineLatencyMs = 30f, engineOutputBluetooth = true, engineOutputLabel = "Lexus")
        assertEquals(220f, latencyMs(playing), 0.5f)
        assertEquals("another car", 200f, latencyMs(playing.copy(engineOutputLabel = "Other")), 0f)
    }

    @Test
    fun thePhonesOwnSpeakerIsPointedOut() {
        bluetooth = null
        store.speakerDelay = SpeakerDelay("Lexus", 150f)
        run(positions = 1)
        assertTrue(check.notes.first().warning)
        assertEquals("the car's delay stays", SpeakerDelay("Lexus", 150f), store.speakerDelay)
    }

    @Test
    fun aSilentCarGivesAReasonAndNoAdvice() {
        gains = listOf(0.0)
        run(positions = 3)
        assertEquals(3, loudness.size)
        assertTrue("each try is louder", loudness == loudness.sorted().distinct())
        assertTrue(check.failed)
        assertTrue(check.status, "did not hear" in check.status)
        assertNull(screen.value.audioCurrent)
    }

    @Test
    fun aFailedCheckDoesNotPassOffOtherNumbersAsItsOwn() {
        CabinAdviceControl(core).runAudioDemo()
        assertTrue(check.fresh)
        gains = listOf(0.0)
        run(positions = 1)
        assertNull("the demo is gone", screen.value.audioCurrent)
        gains = listOf(0.3)
        run(positions = 1)
        assertTrue(check.fresh)
        gains = listOf(0.0)
        run(positions = 1)
        assertFalse("the earlier result is marked as such", check.fresh)
        assertEquals(emptyList<Any>(), check.notes)
    }

    @Test
    fun aRecordingThatIsTooLoudIsRepeatedSofter() {
        gains = listOf(9.0, 0.3)
        run(positions = 1)
        assertEquals(2, loudness.size)
        assertTrue(loudness[1] < loudness[0] / 2)
        assertFalse(check.failed)
    }

    @Test
    fun aFailedLaterPositionIsLeftOut() {
        gains = listOf(0.3, 0.0, 0.0, 0.0, 0.3)
        run(positions = 3)
        assertEquals("Done. Average of 2 positions.", check.status)
    }

    @Test
    fun itCanBeStoppedBetweenPositions() {
        control.setPositions(3)
        control.start()
        runFor(1_500)
        assertTrue(check.status, "move the phone" in check.status)
        control.stop()
        runFor(10_000)
        assertEquals("Stopped.", check.status)
        assertFalse(screen.value.audioBusy)
        assertEquals(1, loudness.size)
        control.start()
        runFor(60_000)
        assertEquals("Done. Average of 3 positions.", check.status)
    }
}
