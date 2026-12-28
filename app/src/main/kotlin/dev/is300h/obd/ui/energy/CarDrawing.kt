package dev.is300h.obd.ui.energy

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import dev.is300h.obd.lfa.Hot

private const val WHEEL = 7.4f

private val Body = Path().apply {
    moveTo(10.5f, 34f)
    lineTo(5.5f, 32.5f)
    cubicTo(4f, 28f, 4f, 22f, 6f, 19f)
    cubicTo(11f, 17.4f, 15f, 17f, 19f, 16.4f)
    cubicTo(27f, 9f, 34f, 4f, 45f, 3.4f)
    cubicTo(56f, 3f, 62f, 8f, 69.5f, 15.6f)
    cubicTo(79f, 16.6f, 89f, 19f, 93f, 23f)
    cubicTo(96f, 26f, 96f, 30f, 95f, 33.5f)
    lineTo(89.5f, 35f)
    cubicTo(88f, 28.4f, 72f, 28.4f, 70.5f, 36f)
    lineTo(29.5f, 36f)
    cubicTo(28f, 28.4f, 12f, 28.4f, 10.5f, 34f)
    close()
}

private val Glass = Path().apply {
    moveTo(23.5f, 16.2f)
    cubicTo(30f, 9.6f, 36f, 6.4f, 45f, 6f)
    cubicTo(54f, 5.7f, 59f, 9.6f, 65f, 15.6f)
    close()
    moveTo(44f, 6f)
    lineTo(45.5f, 16f)
}

/** The outline of a sedan, as if looked through. One unit is a hundredth of the drawing's width. */
internal fun DrawScope.drawCar() {
    val light = Brush.verticalGradient(listOf(Color(0xFF26313A), Color(0xFF0C1014)), 0f, 36f)
    drawPath(Body, light)
    drawPath(Body, Color(0xFF6D7A85).copy(alpha = 0.25f), style = Stroke(1.6f, join = StrokeJoin.Round))
    drawPath(Body, Brush.verticalGradient(listOf(Color(0xFFE3E9EE), Color(0xFF55616B)), 3f, 36f), style = Stroke(0.45f, join = StrokeJoin.Round))
    drawPath(Glass, Color(0xFF8B98A3).copy(alpha = 0.5f), style = Stroke(0.3f, join = StrokeJoin.Round))
    drawLine(Color.White, Offset(90f, 22.6f), Offset(94f, 25f), 0.9f, StrokeCap.Round)
    drawLine(Hot, Offset(5.4f, 21.5f), Offset(9.5f, 21f), 0.9f, StrokeCap.Round)
}

/** A wheel, turned by [degrees]. */
internal fun DrawScope.drawWheel(center: Offset, degrees: Float, tint: Color?) {
    tint?.let { drawCircle(Brush.radialGradient(listOf(it.copy(alpha = 0.5f), Color.Transparent), center, WHEEL * 1.7f), WHEEL * 1.7f, center) }
    drawCircle(Color(0xFF0A0C0F), WHEEL, center)
    drawCircle(Color(0xFF3B444D), WHEEL, center, style = Stroke(0.5f))
    val rim = Brush.linearGradient(listOf(Color(0xFFF1F4F6), Color(0xFF7C868F)), center - Offset(4f, 5f), center + Offset(4f, 5f))
    drawCircle(rim, WHEEL * 0.74f, center, style = Stroke(0.6f))
    rotate(degrees, center) {
        repeat(5) { spoke ->
            rotate(spoke * 72f, center) {
                val rimY = center.y - WHEEL * 0.72f
                drawLine(rim, center - Offset(0.5f, 1f), Offset(center.x - 1.5f, rimY), 0.6f, StrokeCap.Round)
                drawLine(rim, center - Offset(-0.5f, 1f), Offset(center.x + 1.5f, rimY), 0.6f, StrokeCap.Round)
            }
        }
    }
    drawCircle(tint ?: Color(0xFF9AA5AE), 1.3f, center)
}

/** The road passes under the car. */
internal fun DrawScope.drawRoad(moved: Float) {
    val fade = Brush.horizontalGradient(0f to Color.Transparent, 0.15f to Color(0xFF6B7680), 0.85f to Color(0xFF6B7680), 1f to Color.Transparent, startX = 0f, endX = 100f)
    drawLine(fade, Offset(0f, 48.2f), Offset(100f, 48.2f), 0.3f)
    drawLine(fade, Offset(0f, 50.6f), Offset(100f, 50.6f), 0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 7f), moved))
}
