package dev.is300h.obd.ui

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import dev.is300h.obd.lfa.ClusterActions
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.UrgentNotice
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The urgent banner can be read and tapped on a small phone, also with large text. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = android.app.Application::class, qualifiers = "w360dp-h640dp")
class UrgentBannerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var fontScale by mutableFloatStateOf(1f)
    private var opened: ClusterMenu? = null
    private val notice = UrgentNotice("12 V battery not charging", "Drive to a safe place. The car may not start again.")

    private fun check() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                val reading = ClusterReading(demo = false, urgent = notice)
                LfaCluster(reading, ClusterPose(), actions = ClusterActions(onMenu = { opened = it }))
            }
        }
        for (scale in listOf(1f, 2f)) {
            compose.runOnIdle { fontScale = scale }
            compose.onNodeWithText(notice.advice).assertIsDisplayed()
            compose.checkTargets("the urgent dashboard")
            compose.checkText("the urgent dashboard")
        }
        compose.onNodeWithText(notice.title).performClick()
        assertEquals(ClusterMenu.ALERTS, opened)
    }

    @Test
    fun portrait() = check()

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun landscape() = check()
}
