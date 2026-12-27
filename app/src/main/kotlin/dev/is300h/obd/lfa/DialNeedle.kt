package dev.is300h.obd.lfa

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.cluster.LfaStartup
import kotlin.math.cos
import kotlin.math.sin

internal fun polar(c: Offset, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r)
}

internal fun DrawScope.drawStartupDots(c: Offset, r: Float, startup: Float, join: Float) {
    if (join >= 0.98f) return
    for (i in 0 until LfaStartup.TICK_COUNT) {
        val reveal = LfaStartup.dotReveal(startup, i)
        if (reveal <= 0f) continue
        val p = polar(c, r * 0.81f, LfaMath.needleDegrees(LfaMath.RPM_MAX * i / (LfaStartup.TICK_COUNT - 1)))
        drawCircle(Ice.copy(alpha = 0.30f * reveal * (1f - join)), r * 0.030f, p)
        drawCircle(Color.White.copy(alpha = reveal * (1f - join)), r * 0.010f, p)
    }
}

internal fun DrawScope.drawNumerals(c: Offset, r: Float, measurer: TextMeasurer, font: FontFamily, alpha: Float) {
    for (i in 0..LfaMath.SCALE_MAX) {
        val red = i * 1000f >= LfaMath.REDLINE
        val style = TextStyle(
            color = if (red) Hot else Color.White,
            fontSize = (r * 0.128f).toSp(),
            fontFamily = font,
            fontWeight = FontWeight.Bold,
        )
        centered(measurer, i.toString(), style, polar(c, r * NUMERAL_R, LfaMath.needleDegrees(i * 1000f)), alpha)
    }
}

/** Blade of light. It fades out before the readouts instead of crossing them. */
internal fun DrawScope.drawNeedle(c: Offset, r: Float, rpm: Float, sport: Boolean, alpha: Float) {
    val tint = heatColor(LfaLight.trailHeat(rpm, sport))
    val tip = polar(c, r * 0.775f, LfaMath.needleDegrees(rpm))
    drawCircle(
        Brush.radialGradient(listOf(tint.copy(alpha = 0.55f * alpha), Color.Transparent), tip, r * 0.15f),
        r * 0.15f,
        tip,
    )
    rotate(LfaMath.needleDegrees(rpm), c) {
        fun blade(inner: Float, outer: Float, color: Color, strength: Float) {
            val path = Path().apply {
                moveTo(c.x + r * READOUT_R, c.y - r * inner)
                lineTo(c.x + r * 0.795f, c.y - r * outer)
                lineTo(c.x + r * 0.795f, c.y + r * outer)
                lineTo(c.x + r * READOUT_R, c.y + r * inner)
                close()
            }
            drawPath(
                path,
                Brush.horizontalGradient(
                    0f to color.copy(alpha = 0f),
                    0.42f to color.copy(alpha = strength * alpha),
                    1f to color.copy(alpha = strength * alpha),
                    startX = c.x + r * READOUT_R,
                    endX = c.x + r * 0.795f,
                ),
            )
        }
        blade(0.046f, 0.026f, tint, 0.22f)
        blade(0.028f, 0.014f, tint, 0.55f)
        blade(0.017f, 0.007f, Color.White, 1f)
    }
}
