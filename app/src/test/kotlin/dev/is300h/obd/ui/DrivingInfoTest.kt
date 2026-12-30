package dev.is300h.obd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.UrgentNotice
import dev.is300h.obd.ui.theme.DialTheme
import dev.is300h.obd.pid.Mode01Decoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The clock and the driving info on the dashboard. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w360dp-h640dp")
class DrivingInfoTest {
    @get:Rule
    val compose = createComposeRule()

    private var page by mutableStateOf(InfoPage.TRIP)
    private var reading by mutableStateOf(ClusterReading(demo = false))
    private var menu by mutableStateOf(ClusterMenu.DASHBOARD)

    private fun show() = compose.setContent {
        // The app's own theme, because its number font is wider than the default one.
        DialTheme {
            LfaCluster(
                reading, ClusterPose(info = page, menu = menu, slide = if (menu == ClusterMenu.DASHBOARD) 0f else 1f),
                actions = ClusterActions(onInfo = { page = it }),
            )
        }
    }

    private fun tapThroughAllPages() {
        show()
        for (spoken in listOf(
            "19:52. This trip: 18.4 km, 22 min, average 50 kilometers per hour",
            "19:52. Fuel, L/100 km: now 2.8, this trip 6.1, cost about ₪9",
            "19:52. Electric drive: 41% of the trip, 7.5 km",
            "19:52. Power now: 6 kW from the battery",
        )) compose.onNodeWithContentDescription(spoken).performClick()
        assertEquals("the round starts again", InfoPage.TRIP, page)
    }

    /** The longest values a trip can bring must fit their columns, and nothing may move between two readings. */
    private fun longValuesFit() {
        val long = reading.copy(
            clock = "20:00", date = "Wed 30 Dec", tripKm = 888.8f, tripMin = 628, avgKmh = 188f, fuelNow = 99.9f,
            consumption = 28.8f, tripCost = 288f, evShare = 100f, evKm = 888f, packKw = -28f,
        )
        val silent = reading.copy(tripKm = null, tripMin = null, avgKmh = null, fuelNow = null, consumption = null, tripCost = null, evShare = null, evKm = null, packKw = null)
        show()
        val units = mapOf(InfoPage.TRIP to "avg km/h", InfoPage.FUEL to "est. cost", InfoPage.ELECTRIC to "of trip")
        for (next in InfoPage.entries) {
            val places = listOf(long, silent).map { now ->
                compose.runOnIdle { page = next; reading = now }
                compose.waitForIdle()
                compose.checkText("$next")
                compose.checkTargets("$next")
                compose.onNodeWithText(units[next] ?: "Power now", substring = true, useUnmergedTree = true).getUnclippedBoundsInRoot().let { it.left to it.top }
            }
            assertEquals("$next moved", places[0], places[1])
        }
    }

    @Test
    fun aTapGoesThroughAllPages() = tapThroughAllPages()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun aTapGoesThroughAllPagesSideways() = tapThroughAllPages()

    @Test
    fun everyValueFits() = longValuesFit()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun everyValueFitsSideways() = longValuesFit()

    @Test
    fun theClockNeverGoesAway() {
        show()
        compose.onNodeWithText("19:52", useUnmergedTree = true).assertExists()
        compose.runOnIdle { menu = ClusterMenu.TRIP }
        compose.onNodeWithText("19:52", useUnmergedTree = true).assertExists()
        compose.runOnIdle { menu = ClusterMenu.DASHBOARD; reading = reading.copy(urgent = UrgentNotice("Hot", "Stop")) }
        compose.onNodeWithText("19:52", useUnmergedTree = true).assertExists()
    }

    @Test
    fun fuelNowNeedsSpeedAndAnAnswer() {
        fun now(live: Mode01Decoder.LiveSample) = liveReading(ObdUiState(connectedName = "Veepeak", live = live), "").fuelNow
        assertEquals(5f, now(Mode01Decoder.LiveSample(fuelRateLph = 4.0, speedKmh = 80))!!, 0.01f)
        assertEquals("the engine rests", 0f, now(Mode01Decoder.LiveSample(fuelRateLph = 0.0, speedKmh = 80)))
        assertEquals("from the air flow", 4.1f, now(Mode01Decoder.LiveSample(mafGps = 10.0, speedKmh = 80))!!, 0.05f)
        assertNull(now(Mode01Decoder.LiveSample(fuelRateLph = 1.0, speedKmh = 0)))
        assertNull(now(Mode01Decoder.LiveSample(speedKmh = 80)))
    }
}
