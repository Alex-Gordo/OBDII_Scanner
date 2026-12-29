package dev.is300h.obd.ui

import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertTrue
import org.junit.Test

class StarterBatteryScreenTest : AppUiTest() {
    @Test
    fun theDemoReadingIsExplainedAndNotSaved() {
        open(AppScreen.BATTERY12V)
        compose.onNodeWithText("No reading yet.").assertExists()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.BATTERY12V)
        compose.onNodeWithText("12.3 V").assertExists()
        compose.onNodeWithText("Getting low").assertExists()
        compose.onNodeWithText("Demo car, simulated and not saved").assertExists()
        assertTrue(runtime.store.loadResting().isEmpty())
    }
}
