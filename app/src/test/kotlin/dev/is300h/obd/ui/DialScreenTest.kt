package dev.is300h.obd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

/** The dial on its own, driven by hand-made readings. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class DialScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var menu by mutableStateOf(ClusterMenu.DASHBOARD)
    private var sport: Boolean? = null
    private var connects = 0
    private var classics = 0

    private fun show(reading: ClusterReading = ClusterReading(rpm = 2400f, speedKmh = 64f), open: ClusterMenu = ClusterMenu.DASHBOARD) {
        menu = open
        compose.setContent {
            LfaCluster(
                reading,
                ClusterPose(menu = menu, slide = if (menu == ClusterMenu.DASHBOARD) 0f else 1f),
                actions = ClusterActions(
                    onMenu = { menu = it },
                    onConnect = { connects++ },
                    onClassic = { classics++ },
                    onSport = { sport = it },
                ),
            )
        }
    }

    @Test
    fun theMenuButtonOpensTheMenuAndRowsOpenInPlace() {
        show()
        compose.onNodeWithText("Menu").performClick()
        assertEquals(ClusterMenu.HYBRID, menu)
        compose.onNodeWithText("Battery").performScrollTo().performClick()
        compose.onNodeWithText("MIN / MAX").assertExists()
        compose.onNodeWithText("Trip").performScrollTo().performClick()
        compose.onNodeWithText("DISTANCE").assertExists()
        compose.onNodeWithText("MIN / MAX").assertDoesNotExist()
        compose.onNodeWithText("Dashboard").performScrollTo().performClick()
        assertEquals(ClusterMenu.DASHBOARD, menu)
    }

    @Test
    fun settingsSwitchTheFaceAndLeaveForTheClassicScreens() {
        show(open = ClusterMenu.SETTINGS)
        compose.onNodeWithText("Sport").performScrollTo().performClick()
        assertEquals(true, sport)
        compose.onNodeWithText("Normal").performScrollTo().performClick()
        assertEquals(false, sport)
        compose.onNodeWithText("Switch to classic UI").performScrollTo().performClick()
        assertEquals(1, classics)
        compose.onNodeWithText("Connect a car").performScrollTo().performClick()
        assertEquals(1, connects)
    }

    @Test
    fun missingValuesAreDashesInEveryMenu() {
        show(liveReading(ObdUiState(connectedName = "Veepeak"), "08:15"))
        compose.onNodeWithContentDescription("— km/h, — r/min, gear —").assertExists()
        compose.onNodeWithContentDescription("Coolant —, Fuel —, Hybrid battery —, 12 volt battery —").assertExists()
        compose.onNodeWithText("Demo").assertDoesNotExist()
        compose.runOnIdle { menu = ClusterMenu.BATTERY }
        compose.onNodeWithText("— / —").assertExists()
        compose.onNodeWithText("Waiting for HV block data").assertExists()
        compose.runOnIdle { menu = ClusterMenu.ALERTS }
        compose.onNodeWithText("No active alerts").assertExists()
    }

    @Test
    fun aLostLinkSaysSo() {
        show(liveReading(ObdUiState(connectedName = null), "08:15"))
        compose.onNodeWithText("Not connected").assertIsDisplayed().performClick()
        assertEquals("one tap leads back to a car", 1, connects)
    }
}
