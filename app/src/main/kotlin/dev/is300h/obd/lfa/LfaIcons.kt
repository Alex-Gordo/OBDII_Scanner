package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class LfaIcon { ENGINE, BATTERY, MG, COOLANT, VOLT, ALERT, AUDIO, SETTINGS, TRIP }

@Composable
fun LfaGlyph(icon: LfaIcon, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(width = s * 0.08f, cap = StrokeCap.Round)
        when (icon) {
            LfaIcon.ENGINE -> {
                drawRoundRect(tint, Offset(s * 0.18f, s * 0.32f), Size(s * 0.64f, s * 0.40f), CornerRadius(s * 0.06f), style = stroke)
                drawLine(tint, Offset(s * 0.34f, s * 0.32f), Offset(s * 0.34f, s * 0.18f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.66f, s * 0.32f), Offset(s * 0.66f, s * 0.18f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.08f, s * 0.50f), Offset(s * 0.18f, s * 0.50f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
            }
            LfaIcon.BATTERY -> {
                drawRoundRect(tint, Offset(s * 0.16f, s * 0.30f), Size(s * 0.62f, s * 0.42f), CornerRadius(s * 0.06f), style = stroke)
                drawRect(tint, Offset(s * 0.78f, s * 0.42f), Size(s * 0.08f, s * 0.18f))
                drawLine(tint, Offset(s * 0.32f, s * 0.51f), Offset(s * 0.46f, s * 0.51f), strokeWidth = s * 0.08f)
                drawLine(tint, Offset(s * 0.39f, s * 0.42f), Offset(s * 0.39f, s * 0.60f), strokeWidth = s * 0.08f)
            }
            LfaIcon.MG -> {
                drawCircle(tint, radius = s * 0.32f, center = Offset(s * 0.5f, s * 0.5f), style = stroke)
                drawCircle(tint, radius = s * 0.10f, center = Offset(s * 0.5f, s * 0.5f))
            }
            LfaIcon.COOLANT -> {
                drawLine(tint, Offset(s * 0.5f, s * 0.16f), Offset(s * 0.5f, s * 0.58f), strokeWidth = s * 0.10f, cap = StrokeCap.Round)
                drawCircle(tint, radius = s * 0.16f, center = Offset(s * 0.5f, s * 0.70f), style = stroke)
            }
            LfaIcon.VOLT -> {
                val bolt = Path().apply {
                    moveTo(s * 0.58f, s * 0.12f)
                    lineTo(s * 0.32f, s * 0.52f)
                    lineTo(s * 0.50f, s * 0.52f)
                    lineTo(s * 0.40f, s * 0.88f)
                    lineTo(s * 0.70f, s * 0.44f)
                    lineTo(s * 0.52f, s * 0.44f)
                    close()
                }
                drawPath(bolt, tint)
            }
            LfaIcon.ALERT -> {
                val tri = Path().apply {
                    moveTo(s * 0.50f, s * 0.14f)
                    lineTo(s * 0.88f, s * 0.82f)
                    lineTo(s * 0.12f, s * 0.82f)
                    close()
                }
                drawPath(tri, tint, style = stroke)
                drawLine(tint, Offset(s * 0.50f, s * 0.38f), Offset(s * 0.50f, s * 0.58f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
                drawCircle(tint, radius = s * 0.045f, center = Offset(s * 0.50f, s * 0.70f))
            }
            LfaIcon.AUDIO -> {
                drawRect(tint, Offset(s * 0.16f, s * 0.38f), Size(s * 0.16f, s * 0.24f))
                val horn = Path().apply {
                    moveTo(s * 0.32f, s * 0.38f)
                    lineTo(s * 0.52f, s * 0.22f)
                    lineTo(s * 0.52f, s * 0.78f)
                    lineTo(s * 0.32f, s * 0.62f)
                    close()
                }
                drawPath(horn, tint)
                drawArc(tint, 300f, 120f, false, Offset(s * 0.50f, s * 0.30f), Size(s * 0.28f, s * 0.40f), style = stroke)
            }
            LfaIcon.SETTINGS -> {
                drawCircle(tint, radius = s * 0.16f, center = Offset(s * 0.5f, s * 0.5f), style = stroke)
                for (i in 0 until 6) {
                    val a = Math.toRadians(i * 60.0)
                    val c = Offset(s * 0.5f, s * 0.5f)
                    drawLine(
                        tint,
                        Offset(c.x + kotlin.math.cos(a).toFloat() * s * 0.24f, c.y + kotlin.math.sin(a).toFloat() * s * 0.24f),
                        Offset(c.x + kotlin.math.cos(a).toFloat() * s * 0.38f, c.y + kotlin.math.sin(a).toFloat() * s * 0.38f),
                        strokeWidth = s * 0.08f,
                        cap = StrokeCap.Round,
                    )
                }
            }
            LfaIcon.TRIP -> {
                drawCircle(tint, radius = s * 0.30f, center = Offset(s * 0.5f, s * 0.5f), style = stroke)
                drawLine(tint, Offset(s * 0.5f, s * 0.5f), Offset(s * 0.5f, s * 0.28f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
                drawLine(tint, Offset(s * 0.5f, s * 0.5f), Offset(s * 0.68f, s * 0.58f), strokeWidth = s * 0.08f, cap = StrokeCap.Round)
            }
        }
    }
}

fun menuIcon(menu: ClusterMenu): LfaIcon = when (menu) {
    ClusterMenu.DASHBOARD -> LfaIcon.ENGINE
    ClusterMenu.HYBRID -> LfaIcon.MG
    ClusterMenu.BATTERY -> LfaIcon.BATTERY
    ClusterMenu.AUDIO -> LfaIcon.AUDIO
    ClusterMenu.ALERTS -> LfaIcon.ALERT
    ClusterMenu.TRIP -> LfaIcon.TRIP
    ClusterMenu.SETTINGS -> LfaIcon.SETTINGS
}
