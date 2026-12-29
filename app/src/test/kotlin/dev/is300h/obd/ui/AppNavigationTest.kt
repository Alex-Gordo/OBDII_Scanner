package dev.is300h.obd.ui

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** The whole app: which screen opens first, and the ways between the dial and the pages. */
class AppNavigationTest : WholeAppTest() {
    @Test
    fun opensOnTheDialRunningTheDemo() {
        compose.onNodeWithText("DEMO").assertExists()
    }

    @Test
    fun oneTapReachesTheAdapterListAndBackReturnsToTheDial() {
        tap("Connect")
        compose.onNodeWithText("Scan").assertExists()
        assertEquals(AppScreen.CONNECT, viewModel.state.value.screen)
        back()
        compose.onNodeWithText("Scan").assertDoesNotExist()
    }

    @Test
    fun aTapOnTheDialShowsDetailsAndBackClosesThem() {
        compose.onNodeWithContentDescription("km/h", substring = true).performClick()
        settle()
        compose.onNodeWithText("INVERTER").assertExists()
        back()
        compose.onNodeWithText("INVERTER").assertDoesNotExist()
        compose.onNodeWithText("DEMO").assertExists()
    }

    @Test
    fun everyPageOpens() {
        touch()
        tap("Tools")
        for (screen in AppScreen.entries) {
            compose.runOnUiThread { viewModel.setScreen(screen) }
            settle(400)
            assertPage(screen)
        }
    }

    @Test
    fun backReturnsToTheDialAlsoWhenTheAppOpensOnAPage() {
        compose.runOnUiThread { viewModel.setLfaCluster(false) }
        touch()
        tap("Trip")
        back()
        assertDial()
        assertFalse(compose.activity.isFinishing)
    }

    /** All sensors reads many values in every round. Behind the dial they would only slow it down. */
    @Test
    fun theDialDoesNotKeepAllSensorsOpen() {
        for (profile in listOf(VehicleProfiles.GENERIC, VehicleProfiles.IS_300H_2019)) {
            compose.runOnUiThread { viewModel.setProfile(profile) }
            touch()
            tap("Tools")
            tap("All sensors")
            assertPage(AppScreen.SENSORS)
            tap("Dial")
            assertDial()
            assertNotEquals(AppScreen.SENSORS, viewModel.state.value.screen)
            // Connecting picks All sensors as the first page of a car without hybrid values.
            compose.runOnUiThread { viewModel.setScreen(viewModel.state.value.homeScreen()) }
            settle()
            assertNotEquals(AppScreen.SENSORS, viewModel.state.value.screen)
        }
    }

    @Test
    fun theStatusBarIsReadable() {
        val window = compose.activity.window
        assertFalse(WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }
}
