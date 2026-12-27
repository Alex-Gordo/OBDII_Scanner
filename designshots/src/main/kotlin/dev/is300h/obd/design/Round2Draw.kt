package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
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
            drawArc(
                color = look.muted.copy(alpha = 0.35f),
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (redlineFrom != null) {
                val redStart = start + sweep * (redlineFrom / max)
                drawArc(
                    color = look.danger,
                    startAngle = redStart,
                    sweepAngle = sweep * (1f - redlineFrom / max),
                    useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = stroke, cap = StrokeCap.Butt),
                )
            }
            val shown = if (ev) 0f else value
            drawArc(
                color = if (ev) look.ok else look.accent,
                startAngle = start,
                sweepAngle = sweep * (shown / max).coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2, radius * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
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

@Composable
fun Sparkline(values: List<Float>, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(28.dp)) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max().coerceAtLeast(min + 0.01f)
        val path = Path()
        values.forEachIndexed { index, value ->
            val x = size.width * index / (values.lastIndex)
            val y = size.height - ((value - min) / (max - min)) * size.height
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = 3f, cap = StrokeCap.Round))
    }
}

@Composable
fun PowerFlowDiagram(look: Round2Look, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(230.dp).background(look.surface, RoundedCornerShape(look.radius))) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val nodes = listOf(
                Offset(size.width * 0.16f, size.height * 0.30f),
                Offset(size.width * 0.50f, size.height * 0.30f),
                Offset(size.width * 0.84f, size.height * 0.30f),
                Offset(size.width * 0.16f, size.height * 0.72f),
                Offset(size.width * 0.50f, size.height * 0.72f),
            )
            fun arrow(from: Int, to: Int, on: Boolean) {
                drawLine(if (on) look.accent else look.muted, nodes[from], nodes[to], strokeWidth = if (on) 6f else 2f)
            }
            arrow(0, 1, true)
            arrow(1, 2, false)
            arrow(2, 4, true)
            arrow(4, 3, true)
            nodes.forEach { at ->
                drawCircle(look.surface, radius = 30f, center = at)
                drawCircle(look.secondary, radius = 30f, center = at, style = Stroke(width = 3f))
            }
        }
        FlowLabel(look, "ENGINE", "8.1 kW", Alignment.TopStart, 0.02f)
        FlowLabel(look, "MG1", "idle", Alignment.TopCenter, 0f)
        FlowLabel(look, "BATTERY", "6.4 kW", Alignment.TopEnd, 0.02f)
        FlowLabel(look, "WHEELS", "62 km/h", Alignment.BottomStart, 0.02f)
        FlowLabel(look, "MG2", "11.2 kW", Alignment.BottomCenter, 0f)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.FlowLabel(
    look: Round2Look,
    name: String,
    value: String,
    alignment: Alignment,
    pad: Float,
) {
    Column(Modifier.align(alignment).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, color = look.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = look.font)
        Text(value, color = look.accent, fontSize = 11.sp, fontFamily = look.font)
    }
}

@Composable
fun BlockBars(look: Round2Look, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(120.dp).background(look.surface, RoundedCornerShape(look.radius))) {
        val min = Round2Data.blocks.min()
        val max = Round2Data.blocks.max()
        val barW = size.width / Round2Data.blocks.size
        Round2Data.blocks.forEachIndexed { index, volts ->
            val h = ((volts - 14.20) / 0.40 * size.height * 0.85).toFloat().coerceIn(8f, size.height)
            val color = when (volts) {
                min, max -> look.warning
                else -> look.accent
            }
            drawRect(color, Offset(index * barW + 3f, size.height - h), Size(barW - 6f, h))
        }
    }
}

@Composable
fun RtaChart(look: Round2Look, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(140.dp).background(look.surface, RoundedCornerShape(look.radius))) {
        val mid = size.height / 2f
        fun y(db: Double) = mid - (db / 4.0 * mid * 0.8).toFloat()
        drawLine(look.muted, Offset(0f, mid), Offset(size.width, mid), strokeWidth = 2f)
        val measured = Path()
        val target = Path()
        Round2Data.rtaDb.forEachIndexed { index, db ->
            val x = size.width * (index + 0.5f) / Round2Data.rtaDb.size
            if (index == 0) measured.moveTo(x, y(db)) else measured.lineTo(x, y(db))
            val t = Round2Data.targetDb[index]
            if (index == 0) target.moveTo(x, y(t)) else target.lineTo(x, y(t))
        }
        drawPath(target, look.secondary, style = Stroke(width = 3f))
        drawPath(measured, look.accent, style = Stroke(width = 4f))
    }
}
