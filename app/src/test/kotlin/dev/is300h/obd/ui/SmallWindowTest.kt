package dev.is300h.obd.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.dialPlace
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Split screen and pop-up windows are far smaller than a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class)
class SmallWindowTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun theDialKeepsAUsefulSizeInEveryWindow() {
        for (width in 220..900 step 20) for (height in 220..1000 step 20) for (step in -4..14) {
            val place = dialPlace(width.toFloat(), height.toFloat(), step / 10f, Density(1f))
            assertTrue("$width x $height at $step is ${place.radius}", place.radius >= 30f)
            val top = place.center.y - place.radius
            assertTrue("$width x $height at $step starts at $top", top > -place.radius)
        }
    }

    @Test
    fun menusDrawInASmallWindow() {
        var size by mutableStateOf(DpSize(300.dp, 310.dp))
        var slide by mutableFloatStateOf(0f)
        lateinit var view: View
        compose.setContent {
            view = LocalView.current
            val pose = ClusterPose(slide = slide, menu = ClusterMenu.ALERTS)
            LfaCluster(ClusterReading(rpm = 7000f), pose, modifier = Modifier.requiredSize(size))
        }
        for (window in listOf(300 to 310, 320 to 330, 411 to 430, 320 to 240)) for (open in listOf(0f, 0.5f, 1f)) {
            compose.runOnIdle {
                size = DpSize(window.first.dp, window.second.dp)
                slide = open
            }
            // Drawing is what used to crash.
            compose.runOnIdle { view.draw(Canvas(Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888))) }
        }
    }
}
