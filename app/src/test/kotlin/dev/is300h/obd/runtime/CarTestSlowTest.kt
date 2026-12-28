package dev.is300h.obd.runtime

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.cartest.CarTestStep
import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.ui.CarTestState
import dev.is300h.obd.ui.screens.CarTestAnswers
import dev.is300h.obd.ui.screens.CarTestProgress
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** An adapter that is too slow for the questions to single control units. */
@RunWith(RobolectricTestRunner::class)
internal class CarTestSlowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theFileSaysWhatTheAdapterWasTooSlowFor() {
        val file = File.createTempFile("car_test", ".txt")
        val adapter = FakeAdapter(MockObdTransport(VehicleProfiles.IS_300H_2019)).apply { slowMs = 400 }
        // A demo run counts as parked, although the simulated car drives.
        val run = CarTestRun(VehicleProfiles.IS_300H_2019, demo = true, ::simulatedNow, file)
        val scope = CoroutineScope(Dispatchers.Main)
        scope.launch {
            adapter.connect()
            val session = Elm327Session(adapter, scope)
            session.open()
            session.initialize()
            run.record(session, pauseMs = 100) {}
        }
        runFor(600_000)
        scope.cancel()
        assertEquals(CarTestStep.TOO_SLOW, run.test.step)
        assertEquals("You can drive. Recording the car test.", run.notice)
        assertTrue(run.test.leftOut > 0 && run.show(CarTestState()).leftOut == run.test.leftOut)
        run.close(CarTestEnd.STOPPED)
        assertTrue("Left out, because the adapter is too slow: ${run.test.leftOut}" in file.readText())
    }

    @Test
    fun thePageSaysToDriveAndWhatIsMissing() {
        compose.setContent {
            CarTestProgress(CarTestState(running = true, step = CarTestStep.TOO_SLOW, leftOut = 64), onStop = {})
            CarTestAnswers(CarTestState(leftOut = 64))
        }
        compose.onNodeWithText("You can drive now").assertExists()
        compose.onNodeWithText("too slow for 64 of the questions", substring = true).assertExists()
        compose.onNodeWithText("Left out: 64", substring = true).assertExists()
    }
}
