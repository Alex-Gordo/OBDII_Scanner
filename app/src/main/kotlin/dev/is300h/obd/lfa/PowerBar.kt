package dev.is300h.obd.lfa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import dev.is300h.obd.cluster.LfaMath

private const val PodChargeEnd = 0.22f
private const val PodEcoEnd = 0.68f

/** Charge / eco / power bar. Half power is the end of the eco blocks. */
internal fun DrawScope.drawPowerBar(packKw: Float?, x0: Float, x1: Float, measurer: TextMeasurer) {
    val h = size.height
    val span = x1 - x0
    fun px(t: Float) = x0 + span * t
    // Level: charging lights the blue block back from its right edge, driving lights rightward from it.
    val level = LfaMath.powerFraction(packKw)
    val from = if (level < 0f) PodChargeEnd * (1f + level) else PodChargeEnd
    val to = when {
        level <= 0f -> PodChargeEnd
        level <= 0.5f -> PodChargeEnd + (PodEcoEnd - PodChargeEnd) * level / 0.5f
        else -> PodEcoEnd + (1f - PodEcoEnd) * (level - 0.5f) / 0.5f
    }
    val top = h * 0.36f
    val bar = h * 0.17f
    val slant = bar * 0.25f
    val green = Color(0xFF7FE07A)
    fun colorAt(t: Float) = when {
        t < PodChargeEnd -> Ice
        t < PodEcoEnd -> green
        else -> Hot
    }
    fun block(a: Float, b: Float, color: Color) {
        val path = Path().apply {
            moveTo(px(a) + slant, top)
            lineTo(px(b) + slant, top)
            lineTo(px(b) - slant, top + bar)
            lineTo(px(a) - slant, top + bar)
            close()
        }
        drawPath(path, color)
    }
    val edges = listOf(0f, PodChargeEnd, 0.373f, 0.527f, PodEcoEnd, 0.84f, 1f)
    val gap = 0.006f
    edges.zipWithNext { a, b ->
        val color = colorAt((a + b) / 2f)
        block(a + gap, b - gap, Color(0xFF2A3037))
        val litFrom = maxOf(a + gap, from)
        val litTo = minOf(b - gap, to)
        if (litTo > litFrom) {
            block(litFrom, litTo, color)
        }
    }
    for (i in 0..44) {
        val t = i / 44f
        val lit = t in from..to && to > from
        drawLine(colorAt(t).copy(alpha = if (lit) 1f else 0.38f), Offset(px(t), h * 0.18f), Offset(px(t), h * 0.27f), 1.dp.toPx())
    }
    fun label(text: String, color: Color, x: Float) =
        centered(measurer, text, TextStyle(color = color, fontSize = gaugeText(11f)), Offset(x, h * 0.70f), 1f)
    label("CHG", Ice, px(PodChargeEnd / 2f))
    label("ECO", green, px((PodChargeEnd + PodEcoEnd) / 2f))
    label("PWR", Muted, px((PodEcoEnd + 1f) / 2f))
}
