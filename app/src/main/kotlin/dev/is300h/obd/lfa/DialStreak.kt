package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaMath
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

internal fun noise(i: Int, seed: Int): Float {
    var h = i * 374_761_393 + seed * 668_265_263
    h = (h xor (h ushr 13)) * 1_274_126_177
    return ((h xor (h ushr 16)) and 0xFFFF) / 32_767.5f - 1f
}

/** Smooth version of [noise], for the slow bends of the streak. */
internal fun wander(x: Float, seed: Int): Float {
    val i = x.toInt()
    val t = x - i
    return noise(i, seed) + (noise(i + 1, seed) - noise(i, seed)) * t * t * (3f - 2f * t)
}

/** Electric streak between the needle and the lagging trail. It is gone once the needle rests. */
internal fun DrawScope.drawStreak(
    c: Offset,
    r: Float,
    needle: Needle,
    sport: Boolean,
    alpha: Float,
) {
    val rpm = needle.rpm
    val trail = needle.trail
    val gap = abs(rpm - trail)
    val energy = ((gap - 60f) / 700f).coerceIn(0f, 1f) * alpha
    if (energy <= 0.02f) return
    val dir = if (trail < rpm) -1f else 1f
    val reach = min(gap * 1.7f + 300f, 4_200f)
    val end = (rpm + dir * reach).coerceIn(0f, LfaMath.RPM_MAX)
    val a0 = LfaMath.needleDegrees(rpm)
    val a1 = LfaMath.needleDegrees(end)
    val count = max(4, (abs(a1 - a0) / 1.3f).toInt())
    val tint = heatColor(LfaLight.trailHeat(max(rpm, trail), sport))
    val core = lerp(tint, Color.White, 0.62f)
    for (strand in 0 until 2) {
        val path = Path()
        for (i in 0..count) {
            val t = i / count.toFloat()
            // Pinned at the needle, loose in the middle.
            val loose = (t * 5f).coerceAtMost(1f) * (1f - t * 0.5f)
            val jitter = (wander(i / 5f, needle.flicker * 7 + strand) * 0.026f + noise(i, needle.flicker * 11 + strand) * 0.011f) * loose
            val p = polar(c, r * (BAND_OUT - 0.012f + jitter), a0 + (a1 - a0) * t)
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        fun stroke(color: Color, width: Float, strength: Float) = drawPath(
            path,
            Brush.radialGradient(
                0.0f to color.copy(alpha = strength * energy),
                0.6f to color.copy(alpha = strength * energy * 0.7f),
                1.0f to Color.Transparent,
                center = polar(c, r * BAND_OUT, a0),
                radius = r * (0.35f + 1.2f * abs(a1 - a0) / 180f),
            ),
            style = Stroke(r * width, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        if (strand == 0) {
            stroke(tint, 0.075f, 0.20f)
            stroke(tint, 0.034f, 0.45f)
        }
        stroke(core, if (strand == 0) 0.011f else 0.006f, if (strand == 0) 1f else 0.7f)
    }
}
