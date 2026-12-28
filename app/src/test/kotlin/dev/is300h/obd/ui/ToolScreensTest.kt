package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import dev.is300h.obd.health.HealthPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tools that the user operates step by step. */
class ToolScreensTest : AppUiTest() {
    @Test
    fun terminalRefusesAClearCodesRequest() {
        connectDemo()
        open(AppScreen.TERMINAL)
        compose.onNodeWithText("010C").performTextReplacement("04")
        compose.onNodeWithText("Send").performClick()
        waitFor { state.terminal.any { it.contains("Blocked service 0x04") } }
        assertTrue(state.terminal.none { it == "> 04" })
    }

    @Test
    fun healthTestNeedsAConnectionAndWalksThroughItsPhases() {
        open(AppScreen.HEALTH)
        compose.onNodeWithText("Start").assertIsNotEnabled()
        open(AppScreen.CONNECT)
        connectDemo()
        open(AppScreen.HEALTH)
        compose.onNodeWithText("Start").assertIsEnabled().performClick()
        for (next in listOf(HealthPhase.LOAD, HealthPhase.REST_AFTER, HealthPhase.DONE)) {
            val seen = runtime.health.session.recorded.size
            waitFor { runtime.health.session.recorded.size > seen }
            compose.onNodeWithText("Next phase").performClick()
            compose.waitForIdle()
            assertEquals(next, state.healthPhase)
        }
        compose.onNodeWithText("Share test certificate").assertExists()
    }

    @Test
    fun alertThresholdsShowAndSaveTheTypedNumber() {
        open(AppScreen.ALERTS)
        compose.onNodeWithText("0.3").performTextReplacement("0.25")
        compose.onNodeWithText("Save thresholds").performClick()
        compose.waitForIdle()
        assertEquals(0.25, state.alertSettings.blockDeltaV, 0.0)
    }

    @Test
    fun aThresholdThatIsNotANumberCannotBeSaved() {
        open(AppScreen.ALERTS)
        val before = state.alertSettings
        compose.onNodeWithText("0.3").performTextReplacement("0.2.5")
        compose.onNodeWithText("Save thresholds").assertIsNotEnabled()
        compose.onNodeWithText("0.2.5").performTextReplacement("0,25")
        compose.onNodeWithText("Save thresholds").assertIsEnabled().performClick()
        compose.waitForIdle()
        assertEquals(before.copy(blockDeltaV = 0.25), state.alertSettings)
    }

    @Test
    fun theAlertsPageAgreesWithTheDial() {
        connectDemo()
        waitFor { state.checks.lightOn == true }
        open(AppScreen.ALERTS)
        compose.onNodeWithText("No active alerts").assertDoesNotExist()
        for (alert in liveAlerts(state)) compose.onAllNodesWithText(alert.title, substring = true).onFirst().assertExists()
        compose.onNodeWithText("Why is the light on?").performClick()
        compose.waitForIdle()
        assertEquals(AppScreen.FAULTS, state.screen)
    }
}
