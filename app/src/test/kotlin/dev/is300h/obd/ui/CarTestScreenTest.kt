package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.cartest.CarTestStep
import dev.is300h.obd.runtime.runFor
import dev.is300h.obd.runtime.simulatedNow
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The "Test my car" page, on the demo car. */
class CarTestScreenTest : AppUiTest(::simulatedNow) {
    private val test get() = state.checks.carTest

    @Test
    fun oneButtonRecordsAndOneFileIsShared() {
        open(AppScreen.MORE)
        compose.onNodeWithText("Test my car").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.CARTEST, state.screen)
        compose.onNodeWithText("Start").assertIsNotEnabled()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.CARTEST)
        compose.onNodeWithText("Start").performScrollTo().assertIsEnabled().performClick()
        waitFor { test.running && test.left > 0 }
        compose.onNodeWithText("Stay parked").assertExists()
        repeat(4) { if (test.step != CarTestStep.RECORDING) runCatching { waitFor { test.step == CarTestStep.RECORDING } } }
        compose.onNodeWithText("You can drive now").assertExists()
        compose.onNodeWithText("Demo car, simulated", substring = true).assertExists()
        compose.onNodeWithText("Stop and save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(CarTestEnd.STOPPED.text, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Battery block voltages").assertExists()
        compose.onNodeWithText("Demo car, simulated · ${VehicleProfiles.IS_300H_2019.displayName}", substring = true).assertExists()
        compose.onNodeWithText("Share the file").performScrollTo().assertIsEnabled()
        val text = test.saved.single().file.readText()
        assertTrue("DEMO" in text && ",7E2,2181,7EA10" in text)
        compose.onNodeWithText("Start a new test").assertIsEnabled()
    }

    @Test
    fun aCarThatIsNoHybridIsTestedToo() {
        runtime.setProfile(VehicleProfiles.GENERIC.id)
        connectDemo()
        open(AppScreen.CARTEST)
        compose.onNodeWithText("This car profile is not a hybrid", substring = true).assertExists()
        compose.onNodeWithText("Start").performScrollTo().performClick()
        waitFor { test.step == CarTestStep.RECORDING }
        assertTrue(test.results.all { it.probe.request.startsWith("01") })
    }

    @Test
    fun aSavedDriveIsReplayedAndMarkedAsSuch() {
        connectDemo()
        runtime.carTest.start()
        waitFor { test.recorded > 40 }
        runFor(20_000)
        runtime.carTest.stop()
        open(AppScreen.CARTEST)
        compose.onNodeWithText("Open a recording").performScrollTo().assertIsEnabled()
        compose.onNodeWithText("Replay this drive").performScrollTo().performClick()
        waitFor { Thread.sleep(5); state.replay && state.live.speedKmh != null }
        compose.onNodeWithText("Replay").assertExists()
        open(AppScreen.CARTEST)
        compose.onNodeWithText("Stop the replay").performScrollTo().performClick()
        waitFor { state.connectedName == null }
        compose.onNodeWithText("Open a recording").assertExists()
    }
}
