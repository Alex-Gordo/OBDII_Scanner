package dev.is300h.obd.ui

import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.WindowCompat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The whole app: which screen opens first, and the ways between the dial and the pages. */
class AppNavigationTest : WholeAppTest() {
    @Test
    fun opensOnTheDialRunningTheDemo() {
        compose.onNodeWithText("Demo").assertExists()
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
        compose.onNodeWithText("Demo").assertExists()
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

    @Test
    fun theStatusBarIsReadable() {
        val window = compose.activity.window
        assertFalse(WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars)
    }
}
