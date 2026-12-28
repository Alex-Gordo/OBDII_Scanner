package dev.is300h.obd.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.demoAlert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Alerts and the battery score explain themselves on the dial. */
@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class)
class ExplanationScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var tests = 0
    private var faultChecks = 0

    private fun show(menu: ClusterMenu, reading: ClusterReading) = compose.setContent {
        LfaCluster(reading, ClusterPose(slide = 1f, menu = menu), actions = ClusterActions(onBatteryTest = { tests++ }, onFaultCheck = { faultChecks++ }))
    }

    @Test
    fun theFirstAlertIsOpenAndTheNextOpensWithATap() {
        val alerts = listOf(
            demoAlert("HIGH", AlertKind.HV_TEMP, "Battery hot", "46 °C"),
            demoAlert("HIGH", AlertKind.NEW_DTC, "New DTC P0420", "", "P0420"),
        )
        show(ClusterMenu.ALERTS, ClusterReading(alerts = alerts))
        compose.onNodeWithText("What to do").assertIsDisplayed()
        compose.onNodeWithText("catalytic", substring = true).assertDoesNotExist()
        compose.onNodeWithText("P0420", substring = true).performScrollTo().performClick()
        compose.onNodeWithText("catalytic", substring = true).assertExists()
    }

    @Test
    fun theAlertsPageLeadsToTheFaultCheck() {
        show(ClusterMenu.ALERTS, ClusterReading(demo = false, alerts = emptyList()))
        compose.onNodeWithText("Why is the light on?").performScrollTo().performClick()
        assertEquals(1, faultChecks)
    }

    @Test
    fun theScoreSaysWhy() {
        show(ClusterMenu.BATTERY, ClusterReading(demo = false))
        compose.onNodeWithText("Good", substring = true).performClick()
        compose.onNodeWithText("Why 86").assertExists()
        compose.onNodeWithText("Blocks differ while accelerating").assertExists()
        compose.onNodeWithText("Test again").performScrollTo().performClick()
        assertEquals(1, tests)
    }

    @Test
    fun withoutAScoreItSaysHowToGetOne() {
        show(ClusterMenu.BATTERY, ClusterReading(demo = false, health = null))
        compose.onNodeWithText("No score yet", substring = true).performClick()
        compose.onNodeWithText("Open the battery test").assertExists()
    }

    @Test
    fun theDialStaysLargeOverTheMenu() {
        show(ClusterMenu.HYBRID, ClusterReading())
        val dial = compose.onNodeWithContentDescription("0 km/h, 0 r/min, gear D").fetchSemanticsNode().size.width
        val screen = compose.onRoot().fetchSemanticsNode().size.width
        assertTrue("dial $dial of $screen", dial >= screen * 0.75f)
    }
}
