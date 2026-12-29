package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Test

/** Every screen opens, with and without a connection. */
class ScreensTest : AppUiTest() {
    @Test
    fun startsOnTheConnectPageWithoutAConnection() {
        compose.onNodeWithText("Demo adapter").assertIsDisplayed()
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
        compose.onNodeWithText("Hybrid system").assertIsDisplayed()
        for (screen in AppScreen.entries) open(screen)
        tab("Demo")
        assertEquals("the connection at the top opens its page", AppScreen.CONNECT, state.screen)
        compose.onNodeWithText("Disconnect").performClick()
        waitFor { state.connectedName == null }
        compose.onNodeWithText("Disconnect").assertDoesNotExist()
        // Nothing may look live after the link is gone.
        assertEquals(null, state.live.rpm)
        open(AppScreen.OVERVIEW)
        compose.onAllNodesWithText("—").onFirst().assertExists()
    }

    @Test
    fun theStartPageSettingDoesNotMoveYouNow() {
        connectDemo()
        open(AppScreen.SETTINGS)
        compose.onNodeWithText("Open on the dial").performScrollTo().performClick()
        assertEquals(true, state.lfaCluster)
        compose.onNodeWithText("Open on the dial").assertIsDisplayed()
    }

    @Test
    fun aCarWithoutHybridReadingsLeadsToAllSensors() {
        runtime.setProfile(VehicleProfiles.ALL.first { !it.hybridSupported }.id)
        open(AppScreen.OVERVIEW)
        compose.onNodeWithText("All sensors").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.SENSORS, state.screen)
    }
}
