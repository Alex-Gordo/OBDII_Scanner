package dev.is300h.obd.ui.energy

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.flow.first

private const val DASH = 5f
private const val GAP = 4f

private fun EnergyLink.path() = Path().apply {
    moveTo(points.first().x, points.first().y)
    points.drop(1).forEach { lineTo(it.x, it.y) }
}

private val Bend = PathEffect.cornerPathEffect(3f)

/** The empty pipe or cable. */
internal fun DrawScope.drawTrack(link: EnergyLink) =
    drawPath(link.path(), Color(0xFF3A444D), style = Stroke(0.55f, cap = StrokeCap.Round, pathEffect = Bend))

/** Bars of light that run along the way of the power. [strength] fades them in and out. */
internal fun DrawScope.drawPower(link: EnergyLink, strength: Float, moved: Float) {
    if (strength <= 0f) return
    val path = link.path()
    val bars = PathEffect.chainPathEffect(PathEffect.dashPathEffect(floatArrayOf(DASH, GAP), -moved), Bend)
    fun line(width: Float, alpha: Float, effect: PathEffect, color: Color = link.color) =
        drawPath(path, color.copy(alpha = alpha * strength), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = effect))
    line(4.2f, 0.10f, Bend)
    line(2.6f, 0.22f, Bend)
    line(1.7f, 0.95f, bars)
    line(0.6f, 0.9f, bars, Color.White)
}
