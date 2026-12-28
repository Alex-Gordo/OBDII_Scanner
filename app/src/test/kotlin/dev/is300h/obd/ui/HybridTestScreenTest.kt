package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The "Hybrid sensor test" screen, on the demo car. */
class HybridTestScreenTest : AppUiTest() {
    @Test
    fun itShowsWhatTheCarAnswersAndSharesIt() {
        open(AppScreen.HYBRIDTEST)
        compose.onNodeWithText("Start test").assertIsNotEnabled()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.HYBRIDTEST)
        compose.onNodeWithText("Start test").assertIsEnabled().performClick()
        waitFor { state.checks.hybridTest != null && state.checks.hybridTestProgress == null }
        val report = state.checks.hybridTest!!
        assertNull(report.stop)
        assertEquals(report.total, report.results.size)
        compose.onNodeWithText(report.headline).assertExists()
        compose.onNodeWithText("Demo car, simulated · ${VehicleProfiles.IS_300H_2019.displayName} · Checked", substring = true).assertExists()
        compose.onNodeWithText("Battery block voltages").assertExists()
        compose.onNodeWithText("Test again").assertIsEnabled()
        assertTrue(runtime.hybridTest.export()!!.readText().contains("DEMO"))
    }

    @Test
    fun aCarWithoutHybridReadingsCannotBeTested() {
        runtime.setProfile(VehicleProfiles.GENERIC.id)
        connectDemo()
        open(AppScreen.HYBRIDTEST)
        compose.onNodeWithText("Start test").assertIsNotEnabled()
        compose.onNodeWithText("Choose a hybrid car profile first.").assertExists()
    }

    @Test
    fun aLostConnectionEndsTheTest() {
        connectDemo()
        runtime.hybridTest.check()
        runtime.disconnect()
        waitFor { state.connectedName == null && state.checks.hybridTestProgress == null }
        assertNull(state.checks.hybridTest)
    }
}
