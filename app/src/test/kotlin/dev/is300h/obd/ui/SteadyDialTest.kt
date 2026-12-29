package dev.is300h.obd.ui

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.sensors.Judgement
import dev.is300h.obd.sensors.SensorRow
import dev.is300h.obd.sensors.SensorStatus
import dev.is300h.obd.ui.kit.HeroNumber
import dev.is300h.obd.ui.screens.SensorLine
import dev.is300h.obd.ui.theme.DialTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What keeps the numbers on the dial and in its details from shaking. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w411dp-h891dp")
class SteadyDialTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun allDigitsTakeTheSameRoom() {
        compose.setContent {
            DialTheme {
                Column {
                    for (digit in 0..9) HeroNumber("$digit".repeat(3))
                    for (digit in 0..9) Text("$digit".repeat(4))
                }
            }
        }
        for (count in 3..4) {
            val widths = (0..9).map { compose.onNodeWithText("$it".repeat(count)).getUnclippedBoundsInRoot().width }.toSet()
            assertEquals("widths of $count digits: $widths", 1, widths.size)
        }
    }

    @Test
    fun theDetailsKeepTheirPlaces() {
        val blocks = List(16) { 14.2f + it / 100f }
        val full = ClusterReading(inverterC = 9f, demo = false, connected = true, rpm = 900f, mg1Rpm = 9f, mg2Rpm = -11f, packKw = 1.2f, tripKm = 9.9f, volts = 9.9f, blocks = blocks, blockMin = 9.99f, blockMax = 9.99f)
        val other = ClusterReading(inverterC = null, demo = false, connected = true, blindSpots = listOf("coolant", "12 volt battery"), rpm = 4100f, mg1Rpm = -1111f, mg2Rpm = null, packKw = -11.1f, tripKm = 111.1f, volts = 14.4f, blocks = emptyList(), blockMin = null, blockMax = null)
        var reading by mutableStateOf(full)
        var menu by mutableStateOf(ClusterMenu.HYBRID)
        compose.setContent { DialTheme { LfaCluster(reading, ClusterPose(menu = menu, slide = 1f)) } }
        for ((page, labels) in mapOf(
            ClusterMenu.HYBRID to listOf("MG1", "MG2", "SOC", "All sensors"),
            ClusterMenu.TRIP to listOf("DISTANCE", "TIME", "L/100", "Statistics"),
            ClusterMenu.BATTERY to listOf("MIN / MAX", "GAP", "TEMP", "INV "),
            ClusterMenu.ALERTS to listOf("Why is the light on?", "INV "),
        )) {
            menu = page
            reading = full
            compose.waitForIdle()
            val before = labels.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() }
            reading = other
            compose.waitForIdle()
            assertEquals("$page", before, labels.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot() })
            if (page == ClusterMenu.BATTERY) compose.onNodeWithText("Waiting for HV block data").assertDoesNotExist()
        }
    }

    @Test
    fun manyFaultCodesLeaveRoomForTheName() {
        val codes = listOf("P0420", "P0A80", "P3000", "P0300", "P0171", "U0100").joinToString()
        val row = SensorRow("Fault codes", codes, Judgement(SensorStatus.BAD, "At least one needs attention soon"))
        compose.setContent { DialTheme { Box(Modifier.width(328.dp)) { SensorLine(row, first = true, last = true) } } }
        val name = compose.onNodeWithText("Fault codes", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue("the name is ${name.width} wide", name.width >= 80.dp)
    }
}
