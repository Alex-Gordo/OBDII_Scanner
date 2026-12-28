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

private const val WHEEL = 7.7f

private val Body = Path().apply {
    moveTo(10.3f, 37f)
    lineTo(5f, 35.5f)
    cubicTo(3.4f, 31f, 3.4f, 24f, 5f, 19.6f)
    cubicTo(10f, 18f, 15f, 17.6f, 20.5f, 17.2f)
    cubicTo(27f, 11.4f, 33f, 6.6f, 42f, 6f)
    cubicTo(54f, 5.4f, 61f, 9.6f, 70f, 16.8f)
    cubicTo(80f, 17.8f, 90f, 19.6f, 94.5f, 24f)
    cubicTo(97f, 28f, 97f, 32f, 95.5f, 36f)
    lineTo(89.7f, 37.5f)
    cubicTo(88.4f, 29.2f, 71.6f, 29.2f, 70.3f, 38.5f)
    lineTo(29.7f, 38.5f)
    cubicTo(28.4f, 29.2f, 11.6f, 29.2f, 10.3f, 37f)
    close()
}

private val Glass = Path().apply {
    moveTo(25.5f, 16.9f)
    cubicTo(31f, 11.8f, 35f, 8.8f, 42f, 8.4f)
    cubicTo(52f, 8f, 58f, 11f, 65.2f, 16.7f)
    close()
    moveTo(44.5f, 8.4f)
    lineTo(45.5f, 16.8f)
}

/** The outline of a sedan, as if looked through. One unit is a hundredth of the drawing's width. */
internal fun DrawScope.drawCar() {
    val light = Brush.verticalGradient(listOf(Color(0xFF26313A), Color(0xFF0C1014)), 0f, 36f)
    drawPath(Body, light)
    drawPath(Body, Color(0xFF6D7A85).copy(alpha = 0.25f), style = Stroke(1.6f, join = StrokeJoin.Round))
    drawPath(Body, Brush.verticalGradient(listOf(Color(0xFFE3E9EE), Color(0xFF55616B)), 3f, 36f), style = Stroke(0.45f, join = StrokeJoin.Round))
    drawPath(Glass, Color(0xFF8B98A3).copy(alpha = 0.5f), style = Stroke(0.3f, join = StrokeJoin.Round))
    drawLine(Color.White, Offset(89f, 22.8f), Offset(94.4f, 25.4f), 0.9f, StrokeCap.Round)
    drawLine(Hot, Offset(4.7f, 22.6f), Offset(10f, 22f), 0.9f, StrokeCap.Round)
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
    drawLine(fade, Offset(0f, 48.2f), Offset(100f, 48.2f), 0.3f)
    drawLine(fade, Offset(0f, 50.6f), Offset(100f, 50.6f), 0.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 7f), moved))
}
