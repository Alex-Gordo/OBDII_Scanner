package dev.is300h.obd.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.unit.Density
import dev.is300h.obd.lfa.ClusterAlert
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.SoundStatus
import dev.is300h.obd.lfa.UrgentNotice
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Can a driver hit, read, and hear everything, also on a small phone with large text? */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w360dp-h640dp")
class EaseOfUseTest {
    @get:Rule
    val compose = createComposeRule()

    private var menu by mutableStateOf(ClusterMenu.DASHBOARD)
    private var fontScale by mutableFloatStateOf(1f)
    private val alerts = List(12) { ClusterAlert("HIGH", "Alert $it", "Detail") }
    private val busy = ClusterReading(rpm = 7800f, speedKmh = 188f, coolantC = 108f, warnCoolant = true, alerts = alerts)

    private val urgent = busy.copy(urgent = UrgentNotice("Hybrid battery overheating", "Drive gently and cool the cabin."))
    private val lost = busy.copy(demo = false, connected = false)
    private var sound by mutableStateOf(SoundStatus.OFF)
    private var reading by mutableStateOf(busy)

    private fun show() = compose.setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
            LfaCluster(reading, ClusterPose(menu = menu, slide = if (menu == ClusterMenu.DASHBOARD) 0f else 1f, sound = sound))
        }
    }

    private fun checkEveryMenu() {
        show()
        for (scale in listOf(1f, 1.3f, 2f)) for (item in ClusterMenu.entries) {
            compose.runOnIdle { fontScale = scale; menu = item }
            compose.waitForIdle()
            compose.checkTargets("$item at text size $scale")
            compose.checkText("$item at text size $scale")
        }
    }

    private fun checkDashboard(vararg readings: ClusterReading) {
        show()
        for (now in readings) for (scale in listOf(1f, 2f)) for (status in listOf(SoundStatus.OFF, SoundStatus.NO_DATA)) {
            compose.runOnIdle { fontScale = scale; reading = now; sound = status }
            compose.waitForIdle()
            compose.checkTargets("the dial")
            compose.checkText("the dial")
            // These two lines are also what a screen reader says.
            val lamps = compose.onNodeWithContentDescription("Warning: coolant").fetchSemanticsNode()
            val dial = compose.onNodeWithContentDescription("188 km/h, 7800 r/min, gear D").fetchSemanticsNode()
            compose.checkNoOverlap(lamps.boundsInRoot, dial.boundsInRoot)
        }
    }

    @Test
    fun menusFitASmallPortraitPhone() = checkEveryMenu()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun menusFitASmallLandscapePhone() = checkEveryMenu()

    @Test
    fun nothingCoversThePortraitDial() = checkDashboard(busy, lost, urgent)

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun nothingCoversTheLandscapeDial() = checkDashboard(busy, lost)
}
