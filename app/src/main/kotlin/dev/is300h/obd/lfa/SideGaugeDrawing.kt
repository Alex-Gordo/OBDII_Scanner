package dev.is300h.obd.lfa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

internal val Track = Color(0xFF20262C)

internal fun DrawScope.drawSideGauge(
    gauge: SideGauge,
    c: Offset,
    radius: Float,
    layout: GaugeLayout,
    alpha: Float,
    measurer: TextMeasurer,
) {
    // Every gauge fills upward. `up` is +1 when growing angles move up the screen (left side).
    val up = if (gauge.left) 1f else -1f
    val zero = if (gauge.left) 180f else 0f
    val low = if (gauge.upper) layout.offset else -(layout.offset + layout.sweep)
    val start = zero + up * low
    val sweep = up * layout.sweep
    val r = radius * layout.arcRadius
    val w = radius * 0.034f
    fun point(rr: Float, t: Float): Offset {
        val a = Math.toRadians((start + sweep * t).toDouble())
        return Offset(c.x + cos(a).toFloat() * rr, c.y + sin(a).toFloat() * rr)
    }
    fun arc(rr: Float, from: Float, to: Float, color: Color, width: Float) = drawArc(
        color.copy(alpha = color.alpha * alpha), start + sweep * from, sweep * (to - from), false,
        Offset(c.x - rr, c.y - rr), Size(rr * 2f, rr * 2f), style = Stroke(width),
    )
    fun mark(t: Float, color: Color) =
        drawLine(color.copy(alpha = alpha), point(r - w * 0.7f, t), point(r + w * 1.6f, t), radius * 0.009f)

    val rail = Color(0xFF7D858C)
    arc(r + w * 1.25f, 0f, 1f, rail.copy(alpha = 0.8f), radius * 0.006f)
    arc(r, 0f, 1f, Track, w)
    val fraction = gauge.fraction?.coerceIn(0f, 1f)
    if (fraction != null) {
        val tint = gauge.warn ?: Color(0xFFD9E1E8)
        val steps = 14
        for (i in 0 until steps) {
            val from = fraction * i / steps
            // A hair of overlap hides the seams between the shaded steps.
            val to = (fraction * (i + 1) / steps + 0.004f).coerceAtMost(fraction)
            arc(r, from, to, tint.copy(alpha = 0.38f + 0.62f * (i + 1) / steps), w)
        }
        mark(fraction, Color.White)
    }
    for (i in 1..3) {
        drawLine(rail.copy(alpha = 0.7f * alpha), point(r + w * 0.6f, i / 4f), point(r + w * 1.25f, i / 4f), radius * 0.006f)
    }
    mark(0f, if (gauge.redAtFull) rail else Hot)
    mark(1f, if (gauge.redAtFull) Hot else rail)

    // Value outside the arc, icon right under it.
    val text = buildAnnotatedString {
        append(gauge.value)
        if (gauge.value != "—") withStyle(SpanStyle(color = Muted, fontWeight = FontWeight.Normal)) { append(gauge.unit) }
    }
    val label = measurer.measure(
        text,
        TextStyle(color = gauge.warn ?: Color.White, fontSize = gaugeText(16f), fontWeight = FontWeight.SemiBold, fontFeatureSettings = EQUAL_DIGITS),
        maxLines = 1,
        softWrap = false,
    )
    val icon = 20.dp.toPx()
    val anchor = point(r + w * 1.6f + 9.dp.toPx(), 0.5f)
    val edge = 6.dp.toPx()
    val x = (if (gauge.left) anchor.x - label.size.width else anchor.x)
        .coerceAtMost(size.width - edge - label.size.width).coerceAtLeast(edge)
    val stackH = label.size.height + icon
    // Beside the dial the label centres on the arc. In a corner it grows away from the dial.
    val y = when {
        layout.offset < 20f -> anchor.y - stackH / 2f
        gauge.upper -> anchor.y - stackH
        else -> anchor.y
    }
    drawText(label, topLeft = Offset(x, y), alpha = alpha)
    val iconX = if (gauge.left) anchor.x - icon / 2f else anchor.x + icon / 2f
    drawGlyph(gauge.icon, Offset(iconX, y + label.size.height + icon * 0.55f), icon, (gauge.warn ?: Color(0xFFA7AFB6)).copy(alpha = alpha))
}
