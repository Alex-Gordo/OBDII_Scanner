package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaMath
import kotlin.math.pow

internal fun heatColor(heat: Float): Color =
    if (heat <= 1f) lerp(Ice, Heat, heat.coerceIn(0f, 1f)) else lerp(Heat, Hot, (heat - 1f).coerceIn(0f, 1f))

/** Colour of the light at one mark. The whole trail warms up as the needle climbs. */
internal fun trailColor(at: Float, needle: Float, sport: Boolean): Color =
    heatColor(LfaLight.trailHeat(at + (needle - at).coerceAtLeast(0f) * 0.45f, sport))

internal fun DrawScope.drawTrail(c: Offset, r: Float, rpm: Float, trail: Float, sport: Boolean, alpha: Float) {
    // Rising: light from 0 up to the needle. Falling: the part the needle just left fades out behind it.
    band(c, r, 0f, rpm, rpm, sport, alpha)
    if (trail > rpm + 30f) band(c, r, rpm, trail, trail, sport, alpha * 0.75f, fadeOut = true)
}

internal fun DrawScope.band(
    c: Offset,
    r: Float,
    from: Float,
    to: Float,
    needle: Float,
    sport: Boolean,
    alpha: Float,
    fadeOut: Boolean = false,
) {
    val start = LfaMath.needleDegrees(from)
    val sweep = LfaMath.needleDegrees(to) - start
    if (sweep < 0.5f) return
    val steps = 12
    fun light(peak: Float, floor: Float): Brush {
        val stops = Array(steps + 2) { i ->
            if (i > steps) {
                1f to Color.Transparent
            } else {
                val t = i / steps.toFloat()
                val shape = if (fadeOut) 1f - t else t.pow(1.4f)
                val color = trailColor(from + (to - from) * t, needle, sport)
                (sweep / 360f * t) to color.copy(alpha = alpha * (floor + (peak - floor) * shape))
            }
        }
        return Brush.sweepGradient(*stops, center = c)
    }
    rotate(start, c) {
        fun lit(brush: Brush, at: Float, width: Float) =
            drawArc(brush, 0f, sweep, false, Offset(c.x - at, c.y - at), Size(at * 2f, at * 2f), style = Stroke(width))
        val mid = (BAND_IN + BAND_OUT) / 2f * r
        val width = (BAND_OUT - BAND_IN) * r
        lit(light(0.80f, 0.22f), mid, width)
        // Darken the middle of the band so both rims read as the light source.
        lit(
            Brush.radialGradient(
                0.725f to Face.copy(alpha = 0.35f),
                0.82f to Face.copy(alpha = 0.72f),
                0.90f to Face.copy(alpha = 0.50f),
                1.00f to Color.Transparent,
                center = c,
                radius = r * BAND_OUT,
            ),
            mid,
            width + 1f,
        )
        lit(light(0.28f, 0.08f), r * BAND_OUT, r * 0.060f)
        lit(light(0.55f, 0.20f), r * BAND_OUT, r * 0.024f)
        lit(light(1.00f, 0.60f), r * BAND_OUT, r * 0.009f)
        lit(light(0.90f, 0.25f), r * BAND_IN, r * 0.006f)
    }
}
