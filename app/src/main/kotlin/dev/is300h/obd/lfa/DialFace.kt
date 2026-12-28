package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import dev.is300h.obd.cluster.LfaMath

internal fun DrawScope.arc(c: Offset, r: Float, start: Float, sweep: Float, color: Color, width: Float) =
    drawArc(color, start, sweep, false, Offset(c.x - r, c.y - r), Size(r * 2f, r * 2f), style = Stroke(width))

internal fun DrawScope.drawFace(c: Offset, r: Float, sport: Boolean) {
    drawCircle(Color.Black, r * BEZEL_IN, c)
    drawCircle(
        Brush.radialGradient(
            0.00f to Color(0xFF0B0E12),
            0.62f to Face,
            0.90f to Color(0xFF10141A),
            1.00f to Color(0xFF020203),
            center = c,
            radius = r * BEZEL_IN,
        ),
        r * BEZEL_IN,
        c,
    )
    // Brushed sheen: faint light wedges turning around the centre.
    val sheen = if (sport) Color(0xFFFFB79A) else Color(0xFFBFD6E8)
    // From just past 3 o'clock to where the sheen ends. A full circle shows its seam there as a bright line on some GPUs.
    val edge = r * BAND_OUT
    drawArc(
        Brush.sweepGradient(
            0.00f to Color.Transparent,
            0.10f to sheen.copy(alpha = 0.09f),
            0.20f to Color.Transparent,
            0.52f to Color.Transparent,
            0.64f to sheen.copy(alpha = 0.10f),
            0.76f to Color.Transparent,
            1.00f to Color.Transparent,
            center = c,
        ),
        1f, 272f, true,
        Offset(c.x - edge, c.y - edge), Size(edge * 2f, edge * 2f),
    )
    // Redline glow on the face.
    val redStart = LfaMath.needleDegrees(LfaMath.REDLINE)
    val redSweep = LfaMath.needleDegrees(LfaMath.RPM_MAX) - redStart
    val mid = (BAND_IN + BAND_OUT) / 2f * r
    drawArc(
        Brush.radialGradient(
            0.72f to Color.Transparent,
            1.00f to Hot.copy(alpha = 0.42f),
            center = c,
            radius = r * BAND_OUT,
        ),
        redStart, redSweep, false,
        Offset(c.x - mid, c.y - mid), Size(mid * 2f, mid * 2f),
        style = Stroke((BAND_OUT - BAND_IN) * r),
    )
    arc(c, r * BAND_OUT, redStart, redSweep, Hot.copy(alpha = 0.25f), r * 0.022f)
    arc(c, r * BAND_OUT, redStart, redSweep, Hot, r * 0.007f)
    drawCircle(Color(0xFF5B6670).copy(alpha = 0.55f), r * BAND_IN, c, style = Stroke(r * 0.004f))
}

internal fun DrawScope.drawTicks(c: Offset, r: Float) {
    for (i in 0..80) {
        val rpm = i * 100f
        val deg = LfaMath.needleDegrees(rpm)
        val major = i % 10 == 0
        val half = i % 5 == 0
        val red = rpm >= LfaMath.REDLINE
        val inner = if (major) 0.778f else if (half) 0.795f else 0.812f
        val color = when {
            red -> Hot.copy(alpha = if (half) 1f else 0.75f)
            half -> Color(0xFFE6EAED)
            else -> Color(0xFF6B737A)
        }
        val width = if (major) 0.017f else if (half) 0.009f else 0.0055f
        drawLine(color, polar(c, r * inner, deg), polar(c, r * TICK_OUT, deg), r * width)
    }
}
