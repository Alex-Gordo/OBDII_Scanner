package dev.is300h.obd.ui.energy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.is300h.obd.lfa.Hot

/** The car from its side, as if looked through. One unit is a hundredth of the drawing's width. */
internal fun DrawScope.drawCar() {
    val roof = at(0, 1430).y
    val paint = Brush.verticalGradient(0f to Color(0xFF3A464F), 0.35f to Color(0xFF1B232A), 1f to Color(0xFF0B0E12), startY = roof, endY = GROUND)
    val edge = Brush.verticalGradient(listOf(Color(0xFFF0F4F7), Color(0xFF7C8994), Color(0xFF4A555F)), roof, GROUND - 3f)
    drawPath(Body, paint)
    drawPath(Glass, Brush.verticalGradient(listOf(Color(0xFF0B1015), Color(0xFF25313A)), roof, at(0, 1000).y))
    drawPath(Glass, Color(0xFFB4C0C9).copy(alpha = 0.7f), style = Stroke(0.25f, join = StrokeJoin.Round))
    drawPath(Creases, Color(0xFF8B98A3).copy(alpha = 0.32f), style = Stroke(0.22f, cap = StrokeCap.Round))
    drawPath(Nose, Color(0xFF8B98A3).copy(alpha = 0.5f), style = Stroke(0.25f, join = StrokeJoin.Round))
    drawPath(Body, Color(0xFF8FA0AE).copy(alpha = 0.18f), style = Stroke(1.3f, join = StrokeJoin.Round))
    drawPath(Body, edge, style = Stroke(0.4f, join = StrokeJoin.Round))
    drawPath(Mirror, Color(0xFF2A343C))
    drawPath(Mirror, Color(0xFFB4C0C9), style = Stroke(0.22f))
    drawPath(HeadLight, Color(0xFFE9F4FF))
    drawPath(DayLight, Color.White, style = Stroke(0.4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(TailLight, Hot)
}

/** A wheel, turned by [degrees]. */
internal fun DrawScope.drawWheel(center: Offset, degrees: Float, tint: Color?) {
    tint?.let { drawCircle(Brush.radialGradient(listOf(it.copy(alpha = 0.5f), Color.Transparent), center, WHEEL * 1.7f), WHEEL * 1.7f, center) }
    drawCircle(Color(0xFF0A0C0F), WHEEL, center)
    drawCircle(Color(0xFF3B444D), WHEEL, center, style = Stroke(0.5f))
    val rim = Brush.linearGradient(listOf(Color(0xFFF1F4F6), Color(0xFF7C868F)), center - Offset(4f, 5f), center + Offset(4f, 5f))
    drawCircle(rim, WHEEL * 0.8f, center, style = Stroke(0.45f))
    rotate(degrees, center) {
        repeat(5) { spoke ->
            rotate(spoke * 72f, center) {
                val rimY = center.y - WHEEL * 0.78f
                drawLine(rim, center - Offset(0.5f, 1f), Offset(center.x - 0.9f, rimY), 0.7f, StrokeCap.Round)
                drawLine(rim, center - Offset(-0.5f, 1f), Offset(center.x + 0.9f, rimY), 0.7f, StrokeCap.Round)
            }
        }
    }
    drawCircle(tint ?: Color(0xFF9AA5AE), 1.3f, center)
}

/** The road passes under the car. */
internal fun DrawScope.drawRoad(moved: Float) {
    val fade = Brush.horizontalGradient(0f to Color.Transparent, 0.15f to Color(0xFF6B7680), 0.85f to Color(0xFF6B7680), 1f to Color.Transparent, startX = 0f, endX = 100f)
    drawLine(fade, Offset(0f, GROUND), Offset(100f, GROUND), 0.3f)
    drawLine(fade, Offset(0f, GROUND + 2.2f), Offset(100f, GROUND + 2.2f), 0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 7f), moved))
}
