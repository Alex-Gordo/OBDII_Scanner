package dev.is300h.obd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The alert sign on the dial. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class AlertChipTest {
    @get:Rule
    val compose = createComposeRule()

    private var menu by mutableStateOf(ClusterMenu.DASHBOARD)

    @Test
    fun onlyAnAlertShowsItsSign() {
        var alerts by mutableStateOf(ClusterReading().alerts)
        compose.setContent { LfaCluster(ClusterReading(alerts = alerts), ClusterPose(), actions = ClusterActions(onMenu = { menu = it })) }
        compose.onNodeWithContentDescription("alert", substring = true).performClick()
        assertEquals(ClusterMenu.ALERTS, menu)
        compose.runOnIdle { alerts = emptyList() }
        compose.onNodeWithContentDescription("alert", substring = true).assertDoesNotExist()
    }
}
