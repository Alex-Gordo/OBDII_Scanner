package dev.is300h.obd.lfa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

internal val StripHeight = 34.dp

internal val PodHeight = 124.dp

internal const val MENU_WIDTH = 0.46f

/** Room for the clock and the driving info on the right of the landscape dashboard. */
internal fun infoWidth(width: Dp): Dp = (width * 0.29f).coerceIn(140.dp, 250.dp)

/** Between the driving info and the edge of the screen, and between it and the gauges. */
internal val InfoMargin = 20.dp
private val InfoGap = 14.dp

/** The buttons above the panel at the foot. */
private val ButtonHeight = 48.dp

/** Only a clearly wide window has room for the driving info beside the dial. A small or almost square split screen has not. */
internal fun isWide(width: Float, height: Float, density: Density) = width > height * 1.3f && width >= 480f * density.density

/** The dial may give up a quarter of its size for the panel at the foot. */
private const val MIN_SHARE = 0.75f

/** A short split screen has no room for the panel at the foot, so there the clock moves to the bottom line. */
internal fun podFits(width: Float, height: Float, density: Density): Boolean = with(density) {
    val h = height - StripHeight.toPx()
    radiusAbovePod(h) >= freeRadius(width, h) * MIN_SHARE
}

private fun freeRadius(width: Float, h: Float) = min(width * 0.40f, h * 0.30f)

/** The largest dial that keeps clear of the buttons over the panel. Its lower gauge labels hang below it. */
private fun Density.radiusAbovePod(h: Float): Float {
    val below = (h - PodHeight.toPx()) / 2f - ButtonHeight.toPx()
    return min(below, (below - 30.dp.toPx()) / 0.86f)
}

/** In a tiny window without the panel, the upper gauge labels must stay below the lamps. */
private fun Density.radiusBelowLamps(h: Float) = max((h / 2f - 82.dp.toPx()) / 0.86f, h * 0.20f)

/** Dial centre and bezel radius in pixels. Shared with the pixel test. */
internal data class DialPlace(val center: Offset, val radius: Float)

/** Largest text size setting the cluster follows. Beyond it the gauges would run into each other. */
internal const val MAX_FONT_SCALE = 1.3f

/** Text painted next to the dial grows with it, not with the phone's text size, so it always fits. */
internal fun Density.gaugeText(size: Float) = size.dp.toSp()

internal fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t

/**
 * Where the dial sits for a menu slide of 0 (dashboard) to 1 (menu open).
 * Landscape keeps it left of the driving info and slides it right of the panel; portrait lifts it above the drawer.
 */
internal fun dialPlace(width: Float, height: Float, slide: Float, density: Density): DialPlace = with(density) {
    val strip = StripHeight.toPx()
    val h = height - strip
    val settled = slide.coerceIn(0f, 1f)
    if (isWide(width, height, density)) {
        val room = width - (infoWidth(width.toDp()) + InfoMargin + InfoGap).toPx()
        val panel = width * MENU_WIDTH
        // Side gauges and their labels need this much room on each side of the bezel.
        val label = 62.dp.toPx()
        val rest = min(h * 0.465f, max((room - 2f * label) / 2f / 1.16f, h * 0.18f))
        val open = min(h * 0.415f, max((width - panel - 2f * label) / 2f / 1.16f, h * 0.18f))
        DialPlace(
            Offset(mix(room / 2f, panel + (width - panel) / 2f + 4.dp.toPx(), slide.coerceAtLeast(-0.03f)), h * 0.505f),
            mix(rest, open, settled),
        )
    } else {
        val pod = podFits(width, height, density)
        val rest = min(freeRadius(width, h), if (pod) radiusAbovePod(h) else radiusBelowLamps(h))
        // The drawer takes two fifths of the screen on every page, so the dial stays large and still.
        // A split screen is too short for both, so there the drawer gives way and scrolls.
        val wanted = max(h * 0.40f, min(250.dp.toPx(), h * 0.50f))
        val top = 66.dp.toPx()
        val open = min(rest, max((h - wanted - top) / 2.05f, h * 0.18f))
        val drawer = min(wanted, h - top - open * 2.05f)
        // Without the panel it still stays clear of the buttons, and a little off the lamps.
        val restY = (h - if (pod) PodHeight.toPx() else 28.dp.toPx()) * 0.50f
        val openY = h - drawer - open * 1.03f - 12.dp.toPx()
        // The drawer covers the overshoot, so the lift only bounces a little.
        DialPlace(Offset(width / 2f, mix(restY, openY, slide.coerceIn(-0.03f, 1.03f))), mix(rest, open, settled))
    }
}

/** The arcs hug the bezel in portrait and beside an open menu, and stand off it on a dashboard with [room] for it. */
internal fun gaugeLayout(landscape: Boolean, settled: Float, room: Float): GaugeLayout =
    if (landscape) {
        GaugeLayout(arcRadius = mix(room.coerceIn(1.10f, 1.30f), 1.10f, settled), offset = mix(4f, 5f, settled), sweep = mix(28f, 30f, settled))
    } else {
        GaugeLayout(arcRadius = 1.09f, offset = 28f, sweep = 28f)
    }
