package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Test
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The ways from the dial to "All sensors" and "Test my car", and back. */
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DialSensorsTest : AppUiTest() {
    private fun settle(ms: Long = 1_600) {
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
    }

    private fun openFromTheDetails(link: String, screen: AppScreen) {
        // The dial moves forever, so the test steps the clock itself.
        compose.mainClock.autoAdvance = false
        runtime.display.setLfaCluster(true)
        compose.onNodeWithText("Dial").performClick()
        settle(4_000)
        compose.onNodeWithContentDescription("km/h", substring = true).performClick()
        settle()
        compose.onNodeWithText(link).assertIsDisplayed().performClick()
        settle()
        assertEquals(screen, state.screen)
        compose.onNodeWithText("Connect to a car first.", substring = true).assertIsDisplayed()
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        settle()
        compose.onNode(isHeading()).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w400dp-h860dp-xhdpi")
    fun upright() = openFromTheDetails("All sensors", AppScreen.SENSORS)

    @Test
    @Config(qualifiers = "w400dp-h860dp-xhdpi")
    fun theCarTestUpright() = openFromTheDetails("Test my car", AppScreen.CARTEST)

    @Test
    @Config(qualifiers = "w860dp-h400dp-land-xhdpi")
    fun theCarTestOnItsSide() = openFromTheDetails("Test my car", AppScreen.CARTEST)

    @Test
    @Config(qualifiers = "w860dp-h400dp-land-xhdpi")
    fun onItsSide() = openFromTheDetails("All sensors", AppScreen.SENSORS)
}
