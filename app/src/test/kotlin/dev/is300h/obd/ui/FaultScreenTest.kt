package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The "Why is the light on?" screen, on the demo car with its worn catalytic converter. */
class FaultScreenTest : AppUiTest() {
    @Test
    fun itAnswersInPlainWords() {
        open(AppScreen.FAULTS)
        compose.onNodeWithText("Check now").assertIsNotEnabled()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.FAULTS)
        compose.onNodeWithText("Check now").assertIsEnabled().performClick()
        waitFor { state.checks.faults != null && !state.checks.readingFaults }
        compose.onNodeWithText("The engine light is on. The car reports P0420.").assertExists()
        compose.onNodeWithText("P0420 · Confirmed").assertExists()
        compose.onNodeWithText("catalytic", substring = true).assertExists()
        compose.onNodeWithText("62 km/h").assertExists()
        compose.onNodeWithText("Brakes (ABS)").assertExists()
        compose.onNodeWithText("Did not answer").assertExists()
        compose.onNodeWithText("Check again").assertIsEnabled()
    }

    @Test
    fun aLostConnectionEndsTheCheckAndTheNextCarStartsEmpty() {
        connectDemo()
        runtime.faults.check()
        runtime.disconnect()
        waitFor { state.connectedName == null && !state.checks.readingFaults }
        assertNull(state.checks.faults)
        open(AppScreen.CONNECT)
        connectDemo()
        assertEquals(CarChecks(), state.checks.copy(lightOn = null, plugVoltage = null))
    }
}
