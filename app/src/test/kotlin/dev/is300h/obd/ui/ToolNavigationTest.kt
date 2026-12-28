package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The small things that made the tools confusing by hand. */
class ToolNavigationTest : AppUiTest() {
    private fun back() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    @Test
    fun backFromAToolReturnsToTheToolList() {
        open(AppScreen.MORE)
        compose.onNodeWithText("Raw terminal").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.TERMINAL, state.screen)
        back()
        assertEquals(AppScreen.MORE, state.screen)
        assertFalse(compose.activity.isFinishing)
    }

    @Test
    fun backFromStatisticsReturnsToTheTripScreen() {
        open(AppScreen.TRIP)
        compose.onNodeWithText("Statistics").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.STATS, state.screen)
        back()
        assertEquals(AppScreen.TRIP, state.screen)
        open(AppScreen.MORE)
        compose.onNodeWithText("Statistics").performClick()
        compose.waitForIdle()
        back()
        assertEquals(AppScreen.MORE, state.screen)
    }

    @Test
    fun theTerminalSendsOnlyWithAConnection() {
        open(AppScreen.TERMINAL)
        compose.onNodeWithText("Send").assertIsNotEnabled()
        compose.onNodeWithText("Connect to a car first.").assertExists()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.TERMINAL)
        compose.onNodeWithText("Send").assertIsEnabled()
    }

    @Test
    fun aSwitchCanBeTappedOnItsName() {
        compose.onNodeWithText("Open on the dial").assertIsOff()
        open(AppScreen.SETTINGS)
        compose.onNodeWithText("Simulated gears").performScrollTo().assertIsOn().performClick()
        compose.onNodeWithText("Simulated gears").assertIsOff()
        assertFalse(state.engineGears)
    }

    @Test
    fun aVolumeThatIsNotANumberCannotBeMeasured() {
        open(AppScreen.AUDIO)
        compose.onNodeWithText("Demo volume step").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("20").performScrollTo().performTextReplacement("loud")
        compose.onNodeWithText("Demo volume step").assertIsNotEnabled()
        compose.onNodeWithText("Enter a whole number").assertExists()
    }

    @Test
    fun theStatusBarStaysReadableOnTheBlackDial() {
        val window = compose.activity.window
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        assertTrue("dark icons on the light screens", bars.isAppearanceLightStatusBars)
        compose.mainClock.autoAdvance = false
        runtime.display.setLfaCluster(true)
        compose.mainClock.advanceTimeBy(1_000)
        assertFalse("light icons on the dial", bars.isAppearanceLightStatusBars)
    }
}
