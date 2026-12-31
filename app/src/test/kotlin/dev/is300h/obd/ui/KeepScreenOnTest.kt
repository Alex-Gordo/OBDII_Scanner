package dev.is300h.obd.ui

import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.runtime.runFor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The screen stays on while the dial shows a car, and only then. */
class KeepScreenOnTest : AppUiTest() {
    private fun View.keepsOn(): Boolean = keepScreenOn || (this is ViewGroup && (0 until childCount).any { getChildAt(it).keepsOn() })

    private fun staysOn(): Boolean {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(1_600)
        compose.waitForIdle()
        return compose.activity.window.decorView.keepsOn()
    }

    @Test
    fun onlyTheDialOfAConnectedCarKeepsItOn() {
        compose.mainClock.autoAdvance = false
        runtime.display.setLfaCluster(true)
        assertFalse("a page", staysOn())
        compose.onNodeWithText("Dial").performClick()
        assertFalse("the made-up drive", staysOn())
        runtime.connectMock()
        runFor(5_000)
        assertTrue("a car", staysOn())
        runtime.display.setKeepScreenOn(false)
        assertFalse("switched off", staysOn())
        runtime.display.setKeepScreenOn(true)
        assertTrue(staysOn())
        runtime.disconnect()
        runFor(1_000)
        assertFalse("disconnected", staysOn())
    }

    @Test
    fun aCarThatIsOffLetsItGoDark() {
        val car = ObdUiState(connectedName = "Veepeak")
        assertTrue(car.dialNeedsScreen)
        assertFalse(car.copy(carOff = true).dialNeedsScreen)
        assertTrue("a lost link that comes back", ObdUiState(linkLost = true, driveMayGoOn = true).dialNeedsScreen)
        assertFalse("a link that is gone", ObdUiState(linkLost = true, reconnecting = true, connecting = true).dialNeedsScreen)
    }

    @Test
    fun theSettingsHaveTheSwitchAndTheBackup() {
        open(AppScreen.SETTINGS)
        compose.onNodeWithText("Keep the screen on").performScrollTo().performClick()
        assertEquals(false, runtime.store.keepScreenOn)
        compose.onNodeWithText("Save a backup").performScrollTo().assertExists()
        compose.onNodeWithText("Restore a backup").performScrollTo().assertExists()
        // As a restored backup does while the page is open.
        runtime.display.saveFuelPrice(7.45)
        compose.onNodeWithText("7.45").assertExists()
    }
}
