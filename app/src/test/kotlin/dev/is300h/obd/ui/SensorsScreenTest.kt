package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import dev.is300h.obd.sensors.StandardSensors
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The "All sensors" page, on the demo car with its stored code. */
class SensorsScreenTest : AppUiTest() {
    private fun shows(text: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text, substring = true))
        compose.onAllNodes(hasText(text, substring = true)).onFirst().assertIsDisplayed()
    }

    private fun openWithDemo() {
        connectDemo()
        open(AppScreen.SENSORS)
        waitFor {
            val scan = state.checks.sensors
            scan.asked && scan.values.size == StandardSensors.offered(scan.supported).size &&
                state.checks.lightOn != null && state.hybrid.mg1Rpm != null
        }
    }

    @Test
    fun itSaysWhatToDoWithoutAConnection() {
        open(AppScreen.MORE)
        compose.onNodeWithText("All sensors").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.SENSORS, state.screen)
        compose.onNodeWithText("Connect to a car first.", substring = true).assertIsDisplayed()
    }

    @Test
    fun itShowsEveryGroupAndTheProblemsFirst() {
        openWithDemo()
        compose.onAllNodesWithText("Engine light", substring = true).onFirst().assertIsDisplayed()
        listOf("P0420", "Coolant", "Fuel trim, long term", "Block voltages", "MG2 torque", "Outside air", "011C: 06").forEach(::shows)
    }

    /** "Why is the light on?" reads the light too, but does not fill the list of codes on this page. */
    @Test
    fun anotherCheckDoesNotMakeTheCodesLookRead() {
        connectDemo()
        runtime.faults.check()
        waitFor { state.checks.faults != null }
        assertTrue("the regular read has not run yet", !state.checks.codesRead && state.lastDtcs.isEmpty())
        open(AppScreen.SENSORS)
        compose.onNodeWithText("None").assertDoesNotExist()
        waitFor { state.checks.codesRead }
        shows("P0420")
    }

    @Test
    fun theExtraSensorsAreOnlyReadWhileThePageIsOpen() {
        openWithDemo()
        open(AppScreen.DASHBOARD)
        waitFor { state.checks.sensors.values.isEmpty() }
        assertTrue("the list of the car is kept", state.checks.sensors.supported.isNotEmpty())
    }

    @Test
    fun theEsShowsItsExtraEngineReadings() {
        runtime.setProfile(VehicleProfiles.ES_300H_2019.id)
        connectDemo()
        open(AppScreen.SENSORS)
        waitFor { state.checks.sensors.engine.size == VehicleProfiles.ES_300H_2019.engineReads.size }
        listOf("not yet confirmed on your car", "Engine oil pressure", "250 kPa", "Misfires, cylinder 2").forEach(::shows)
    }
}
