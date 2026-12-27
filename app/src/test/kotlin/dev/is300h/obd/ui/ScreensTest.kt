package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every screen opens, with and without a connection. */
class ScreensTest : AppUiTest() {
    @Test
    fun startsOnTheLinkScreenWithoutAConnection() {
        compose.onNodeWithText("Vehicle profile").assertIsDisplayed()
        compose.onNodeWithText("Disconnect").assertDoesNotExist()
        compose.onNodeWithText("No adapters yet. Demo adapter works without hardware.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun everyScreenOpensWithoutAConnection() {
        for (screen in AppScreen.entries) {
            open(screen)
            assertEquals(screen, state.screen)
        }
    }

    @Test
    fun demoConnectsFillsEveryScreenAndDisconnects() {
        connectDemo()
        compose.onNodeWithText("Hybrid overview").assertIsDisplayed()
        for (screen in AppScreen.entries) open(screen)
        tab("Dash")
        compose.onNodeWithText("Mode 01 live data").assertIsDisplayed()
        compose.onNodeWithText("Disconnect").performClick()
        waitFor { state.connectedName == null }
        compose.onNodeWithText("Disconnect").assertDoesNotExist()
        // Nothing may look live after the link is gone.
        assertEquals(null, state.live.rpm)
        compose.onAllNodesWithText("—").onFirst().assertExists()
    }

    @Test
    fun lfaClusterOpensOverALiveConnection() {
        connectDemo()
        runtime.display.setLfaCluster(true)
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("Vehicle profile").assertDoesNotExist()
        runtime.display.setLfaCluster(false)
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("OBDII Scanner").assertExists()
    }
}
