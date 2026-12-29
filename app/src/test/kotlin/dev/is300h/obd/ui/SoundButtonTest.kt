package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import dev.is300h.obd.LexusObdApp
import dev.is300h.obd.audio.EngineAudioRoute
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.SoundStatus
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The sound button on the dial. A sound that is on but silent says why. */
@RunWith(RobolectricTestRunner::class)
class SoundButtonTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val app = ApplicationProvider.getApplicationContext<LexusObdApp>()
    private val runtime = app.runtime
    private val state get() = runtime.state.value

    @Before
    fun openTheApp() {
        compose.mainClock.autoAdvance = false
        runtime.setEngineForeground(true)
        val viewModel = ObdViewModel(app)
        compose.setContent { ObdApp(viewModel) }
        settle(4_000)
    }

    @After
    fun stop() = runtime.setEngineForeground(false)

    private fun settle(ms: Long = 500) = compose.mainClock.advanceTimeBy(ms).also { compose.waitForIdle() }

    private fun tapSound() {
        compose.onNodeWithText("Sound").performClick()
        settle()
    }

    @Test
    fun aTapSwitchesTheSoundOnAndOff() {
        tapSound()
        assertTrue(state.engineSound && state.engineGearsPlaying)
        compose.onNodeWithText("On", useUnmergedTree = true).assertExists()
        tapSound()
        assertFalse(state.engineSound)
    }

    @Test
    fun aPauseShowsAndATapKeepsTheSoundOn() {
        tapSound()
        runtime.engine.output.player.onRoute!!(EngineAudioRoute("Phone speaker", false, 0f, paused = true))
        settle()
        compose.onNodeWithText("Paused", useUnmergedTree = true).assertExists()
        tapSound()
        assertTrue(state.engineSound)
    }

    @Test
    fun aLongPressOpensItsSettings() {
        compose.onNodeWithText("Sound").performTouchInput { longClick() }
        settle(2_000)
        compose.onNodeWithText("Demo rev").assertExists()
    }

    @Test
    fun theSoundAlsoPlaysOnThePagesBeforeTheFirstCar() {
        tapSound()
        compose.onNodeWithText("Tools").performClick()
        settle(2_000)
        assertTrue(state.engineGearsPlaying)
    }

    @Test
    fun aSilentSoundSaysWhy() {
        val on = ObdUiState(engineSound = true, engineGearsPlaying = true)
        fun status(state: ObdUiState, reading: ClusterReading = ClusterReading()) = soundStatus(state, reading)
        assertEquals(SoundStatus.ON, status(on))
        assertEquals(SoundStatus.OFF, status(on.copy(engineSound = false)))
        assertEquals(SoundStatus.NO_VOLUME, status(on.copy(engineVolume = 0f, engineGearsPlaying = false)))
        assertEquals(SoundStatus.MOVING, status(on.copy(engineSoundMutedMoving = true, engineGearsPlaying = false)))
        assertEquals(SoundStatus.NO_DATA, status(on.copy(engineGearsPlaying = false)))
        assertEquals(SoundStatus.ENGINE_OFF, status(on.copy(engineGears = false), ClusterReading(rpm = 0f)))
        assertEquals(SoundStatus.NO_DATA, status(on.copy(engineGears = false), ClusterReading(rpm = 0f, rpmKnown = false)))
    }
}
