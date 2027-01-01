package dev.is300h.obd.ui.audio

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.AppUiTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The speaker check is the first thing on the page, and its findings explain themselves. */
class SoundCheckScreenTest : AppUiTest() {
    @Test
    fun theDemoShowsWhatACheckFinds() {
        open(AppScreen.AUDIO)
        compose.onNodeWithText("Check my speakers").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("Show a demo result").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Demo. Made-up numbers, not your car.").assertExists()
        compose.onNodeWithText("48 cm", substring = true).assertDoesNotExist()
        compose.onNodeWithText("The right is 1.4 ms later").performScrollTo().performClick()
        compose.onNodeWithText("48 cm", substring = true).assertExists()
    }

    @Test
    fun withoutTheMicrophoneTheReasonIsAtTheButton() {
        open(AppScreen.AUDIO)
        compose.onNodeWithText("Show a demo result").performScrollTo().performClick()
        compose.runOnIdle { runtime.soundCheck.noMicrophone() }
        compose.waitForIdle()
        val reason = compose.onNodeWithText("needs the microphone", substring = true).fetchSemanticsNode().boundsInRoot
        val button = compose.onNodeWithText("Check my speakers").fetchSemanticsNode().boundsInRoot
        assertTrue(reason.bottom <= button.top)
        compose.onNodeWithText("EARLIER DEMO").assertExists()
    }

    @Test
    fun theNumberOfPositionsCanBeChosen() {
        open(AppScreen.AUDIO)
        compose.onNodeWithText("5").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(5, state.soundCheck.positions)
    }

    @Test
    fun theDemoRattleIsFoundWhereItWasPut() {
        runtime.rattle.runRattleSweep(demo = true)
        val until = System.currentTimeMillis() + 20_000
        while (state.audioBusy && System.currentTimeMillis() < until) {
            Thread.sleep(20)
            compose.waitForIdle()
        }
        assertTrue(state.rattleSummary, "near 80 Hz, 88 Hz." in state.rattleSummary)
    }
}
