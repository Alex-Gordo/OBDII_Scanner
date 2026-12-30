package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaStartup
import kotlin.math.max

/** The whole cluster: dial, side gauges, lamps, menus, and the strip at the foot. */
@Composable
fun LfaCluster(
    reading: ClusterReading,
    pose: ClusterPose,
    needle: Needle = Needle(LfaStartup.needleRpm(pose.startup, reading.rpm)),
    modifier: Modifier = Modifier,
    actions: ClusterActions = ClusterActions(),
) {
    val phone = LocalDensity.current
    val density = Density(phone.density, phone.fontScale.coerceAtMost(MAX_FONT_SCALE))
    CompositionLocalProvider(LocalDensity provides density) {
        BoxWithConstraints(modifier.fillMaxSize().background(Color.Black)) { ClusterLayers(reading, pose, needle, actions) }
    }
}

@Composable
private fun BoxWithConstraintsScope.ClusterLayers(reading: ClusterReading, pose: ClusterPose, needle: Needle, actions: ClusterActions) {
    val density = LocalDensity.current
    val w = constraints.maxWidth.toFloat()
    val h = constraints.maxHeight.toFloat()
    val landscape = isWide(w, h, density)
    val pod = !landscape && podFits(w, h, density)
    val slide = pose.slide.coerceIn(-0.40f, 1.40f)
    val settled = slide.coerceIn(0f, 1f)
    val menuOpen = slide > 0.04f && pose.menu != ClusterMenu.DASHBOARD
    val place = dialPlace(w, h, slide, density)
    val reveal = LfaStartup.sideGaugeReveal(pose.startup)

    val alarm = if (reading.urgent != null || reading.coolantLamp || reading.warnCheckEngine || reading.batteryLamp) 0.32f else 0f
    Canvas(Modifier.fillMaxSize()) {
        val glow = max(LfaLight.haloStrength(needle.rpm, pose.sport), alarm)
        drawHalo(place.center, place.radius, glow * LfaStartup.ringJoin(pose.startup))
    }

    if (menuOpen) {
        if (landscape) {
            val panel = Modifier.width(maxWidth * MENU_WIDTH).height(maxHeight - StripHeight).graphicsLayer {
                alpha = settled
                translationX = (settled - 1f) * size.width * 0.35f
            }
            MenuPanel(reading, pose.menu, pose.sport, actions, panel)
        } else {
            val top = with(density) { (place.center.y + place.radius * 1.03f + 12.dp.toPx()).toDp() }
            val drawer = Modifier.padding(top = top).fillMaxWidth().height((maxHeight - StripHeight - top).coerceAtLeast(0.dp))
                .graphicsLayer { alpha = settled }
            QuickPage(reading, pose.menu, pose.sport, actions, drawer)
        }
    }

    if (reveal > 0.02f) {
        val gauges = gaugeLayout(landscape, settled, room = (place.center.x - with(density) { 62.dp.toPx() }) / place.radius)
        SideGauges(reading, place.center, place.radius, gauges, reveal)
    }

    // The portrait dashboard leaves the mode out, so the speed stands alone.
    MovingDial(reading, pose, needle, place, showMode = landscape || settled > 0.5f, menuOpen, actions)

    if (reveal > 0.02f) {
        WarningLamps(reading, Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 18.dp).graphicsLayer { alpha = reveal })
        val clockShown = !menuOpen && (landscape || pod && reading.urgent == null)
        BottomStrip(reading, showClock = !clockShown, Modifier.align(Alignment.BottomCenter).graphicsLayer { alpha = reveal })
        if (!menuOpen && landscape) {
            val info = Modifier.offset(y = -StripHeight / 2).padding(end = InfoMargin).width(infoWidth(maxWidth))
            InfoColumn(reading, pose.info, actions, info.align(Alignment.CenterEnd).graphicsLayer { alpha = reveal * (1f - settled) })
        }
        if (!menuOpen) DashboardControls(reading, pose, landscape, pod, reveal, reveal * (1f - settled), actions)
    }
}
