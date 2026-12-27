package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GaugeFace(
    look: Round2Look,
    value: Float,
    max: Float,
    label: String,
    unit: String,
    redlineFrom: Float? = null,
    ev: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(modifier.background(look.surface, RoundedCornerShape(look.radius))) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = if (look.gaugeStyle == GaugeStyle.RING) 18f else 10f
            val radius = min(size.width, size.height) * 0.38f
            val center = Offset(size.width / 2f, size.height * 0.52f)
            val start = 140f
            val sweep = 260f
            fun angle(v: Float) = Math.toRadians((start + sweep * (v / max).coerceIn(0f, 1f)).toDouble())
            fun band(color: Color, from: Float, degrees: Float, cap: StrokeCap) = drawArc(
                color = color,
                startAngle = from,
                sweepAngle = degrees,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = cap),
            )
            band(look.muted.copy(alpha = 0.35f), start, sweep, StrokeCap.Round)
            if (redlineFrom != null) {
                val redStart = start + sweep * (redlineFrom / max)
                band(look.danger, redStart, sweep * (1f - redlineFrom / max), StrokeCap.Butt)
            }
            val shown = if (ev) 0f else value
            band(if (ev) look.ok else look.accent, start, sweep * (shown / max).coerceIn(0f, 1f), StrokeCap.Round)
            if (look.gaugeStyle == GaugeStyle.DIAL) {
                for (i in 0..10) {
                    val a = angle(max * i / 10f)
                    val inner = radius - 16f
                    val outer = radius + 8f
                    drawLine(
                        look.secondary,
                        Offset(center.x + cos(a).toFloat() * inner, center.y + sin(a).toFloat() * inner),
                        Offset(center.x + cos(a).toFloat() * outer, center.y + sin(a).toFloat() * outer),
                        strokeWidth = if (i % 2 == 0) 3f else 1.5f,
                    )
                }
                val a = angle(shown)
                drawLine(
                    look.danger,
                    center,
                    Offset(center.x + cos(a).toFloat() * (radius - 22f), center.y + sin(a).toFloat() * (radius - 22f)),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round,
                )
                drawCircle(look.accent, radius = 7f, center = center)
            }
        }
        val readout = if (ev && label == "RPM") "EV" else (if (ev) 0 else value.toInt()).toString()
        Column(Modifier.align(Alignment.Center).padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(readout, color = look.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, fontFamily = look.font)
            Text("$label · $unit", color = look.muted, fontSize = 11.sp, fontFamily = look.font)
        }
    }
}
