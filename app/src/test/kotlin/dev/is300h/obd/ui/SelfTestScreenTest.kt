package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.is300h.obd.selftest.SelfTestReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.junit.Assert.assertNull
import org.junit.Test

/** The "Early engine warnings" screen, on the demo car with its worn catalytic converter. */
class SelfTestScreenTest : AppUiTest() {
    @Test
    fun itNamesTheWeakPartAndTheMisfires() {
        open(AppScreen.SELFTESTS)
        compose.onNodeWithText("Check now").assertIsNotEnabled()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.SELFTESTS)
        compose.onNodeWithText("Check now").assertIsEnabled().performClick()
        waitFor { state.checks.selfTests != null && !state.checks.readingSelfTests }
        compose.onNodeWithText("Outside the car's own limits: Catalytic converter, bank 1. Misfires were counted in cylinder 3.").assertExists()
        compose.onNodeWithText("Measured 0.461, allowed at least 1.000").assertExists()
        compose.onNodeWithText("3 this drive · 0 on average").assertExists()
        compose.onNodeWithText("Check again").assertIsEnabled()
    }

    @Test
    fun aCarWithoutResultsIsNotCalledHealthy() {
        open(AppScreen.SELFTESTS)
        val silent = SelfTestReport(0L, "Test", emptyList(), answered = false)
        (runtime.state as MutableStateFlow).update { it.copy(checks = it.checks.copy(selfTests = silent)) }
        compose.onNodeWithText("The car did not share its self-test results.").assertExists()
        compose.onNodeWithText("Some cars do not offer them.", substring = true).assertExists()
        compose.onNodeWithText("Self-tests").assertDoesNotExist()
    }

    @Test
    fun aLostConnectionEndsTheCheck() {
        connectDemo()
        runtime.selfTests.check()
        runtime.disconnect()
        waitFor { state.connectedName == null && !state.checks.readingSelfTests }
        assertNull(state.checks.selfTests)
    }
}
