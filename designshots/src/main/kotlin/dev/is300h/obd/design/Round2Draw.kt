package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.min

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
