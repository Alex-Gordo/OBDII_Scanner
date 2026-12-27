package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate

internal fun DrawScope.ring(brush: Brush, c: Offset, r: Float, width: Float, alpha: Float = 1f) =
    drawCircle(brush, r, c, alpha, Stroke(width))

internal fun DrawScope.drawBezel(c: Offset, r: Float) {
    val metal = Brush.sweepGradient(
        0.00f to Color(0xFF6B6D70),
        0.08f to Color(0xFF8E9093),
        0.17f to Color(0xFFE4E5E6),
        0.25f to Color(0xFF9FA1A3),
        0.36f to Color(0xFF55575A),
        0.47f to Color(0xFF8A8C8F),
        0.60f to Color(0xFFDADBDC),
        0.68f to Color(0xFFF4F4F4),
        0.76f to Color(0xFF9B9DA0),
        0.90f to Color(0xFFC3C5C7),
        1.00f to Color(0xFF6B6D70),
        center = c,
    )
    val shade = Brush.linearGradient(
        listOf(Color(0xFFF2F2F2), Color(0xFF5B5D60), Color(0xFF2C2E31)),
        start = Offset(c.x - r * 0.5f, c.y - r),
        end = Offset(c.x + r * 0.5f, c.y + r),
    )
    drawCircle(Color(0xFF1A1B1D), r * 0.998f, c)
    ring(metal, c, r * 0.955f, r * 0.078f)
    // Inner chamfer catches the light from the other side.
    rotate(180f, c) { ring(shade, c, r * 0.890f, r * 0.052f) }
    ring(Brush.verticalGradient(listOf(Color.White, Color(0xFF6A6C6F))), c, r * 0.992f, r * 0.006f, 0.8f)
    drawCircle(Color.Black.copy(alpha = 0.55f), r * 0.916f, c, style = Stroke(r * 0.004f))
    drawCircle(Color.White.copy(alpha = 0.35f), r * 0.911f, c, style = Stroke(r * 0.004f))
    for (i in 0 until 12) {
        rotate(i * 30f, c) {
            val w = r * 0.026f
            val top = c.y - r * 0.988f
            val h = r * 0.095f
            drawRect(Color(0xFF3C3E41), Offset(c.x - w / 2f, top), Size(w, h))
            drawRect(Color(0xFF77797C), Offset(c.x - w * 0.18f, top), Size(w * 0.5f, h))
            drawRect(Color.White.copy(alpha = 0.55f), Offset(c.x + w / 2f, top), Size(r * 0.004f, h))
        }
    }
}

/** Red glow behind the bezel. Drawn on the full screen, under everything else. */
internal fun DrawScope.drawHalo(c: Offset, radius: Float, strength: Float) {
    if (strength <= 0.01f) return
    val outer = radius * 1.42f
    drawCircle(
        Brush.radialGradient(
            0.66f to Hot.copy(alpha = 0.80f * strength),
            0.73f to Hot.copy(alpha = 0.48f * strength),
            0.82f to Color(0xFFB01208).copy(alpha = 0.24f * strength),
            1.00f to Color.Transparent,
            center = c,
            radius = outer,
        ),
        outer,
        c,
    )
}
