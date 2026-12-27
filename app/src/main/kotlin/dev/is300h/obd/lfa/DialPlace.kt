package dev.is300h.obd.lfa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

internal val StripHeight = 34.dp

internal val PodHeight = 104.dp

internal const val MENU_WIDTH = 0.46f

/** Dial centre and bezel radius in pixels. Shared with the pixel test. */
internal data class DialPlace(val center: Offset, val radius: Float)

/** Largest text size setting the cluster follows. Beyond it the gauges would run into each other. */
internal const val MAX_FONT_SCALE = 1.3f

/** Text painted next to the dial grows with it, not with the phone's text size, so it always fits. */
internal fun Density.gaugeText(size: Float) = size.dp.toSp()

internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * Where the dial sits for a menu slide of 0 (dashboard) to 1 (menu open).
 * Landscape slides it right of the panel; portrait lifts it above the drawer.
 */
internal fun dialPlace(width: Float, height: Float, slide: Float, density: Density): DialPlace = with(density) {
    val strip = StripHeight.toPx()
    val h = height - strip
    val settled = slide.coerceIn(0f, 1f)
    if (width > height) {
        val rest = h * 0.465f
        val panel = width * MENU_WIDTH
        // Side gauges and their labels need this much room on each side of the bezel.
        val label = 62.dp.toPx()
        val open = min(h * 0.415f, max((width - panel - 2f * label) / 2f / 1.16f, h * 0.18f))
        DialPlace(
            Offset(mix(width / 2f, panel + (width - panel) / 2f + 4.dp.toPx(), slide), h * 0.505f),
            mix(rest, open, settled),
        )
    } else {
        val rest = min(width * 0.40f, h * 0.30f)
        // The drawer takes two fifths of the screen on every page, so the dial stays large and still.
        // A split screen is too short for both, so there the drawer gives way and scrolls.
        val wanted = max(h * 0.40f, min(250.dp.toPx(), h * 0.50f))
        val top = 66.dp.toPx()
        val open = min(rest, max((h - wanted - top) / 2.05f, h * 0.18f))
        val drawer = min(wanted, h - top - open * 2.05f)
        val restY = (h - PodHeight.toPx()) * 0.50f
        val openY = h - drawer - open * 1.03f - 12.dp.toPx()
        // The drawer covers the overshoot, so the lift only bounces a little.
        DialPlace(Offset(width / 2f, mix(restY, openY, slide.coerceIn(-0.03f, 1.03f))), mix(rest, open, settled))
    }
}

/** The arcs hug the bezel in portrait and beside an open menu, and stand off it on the wide dashboard. */
internal fun gaugeLayout(landscape: Boolean, settled: Float): GaugeLayout =
    if (landscape) {
        GaugeLayout(arcRadius = mix(1.30f, 1.10f, settled), offset = mix(4f, 5f, settled), sweep = mix(28f, 30f, settled))
    } else {
        GaugeLayout(arcRadius = 1.09f, offset = 28f, sweep = 28f)
    }
