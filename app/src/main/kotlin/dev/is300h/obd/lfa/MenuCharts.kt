package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** HV blocks as stacked cells. The highest and lowest blocks are amber. Without an answer, [count] columns stay dark. */
@Composable
internal fun BlockBars(blocks: List<Float>, count: Int = blocks.size) {
    Canvas(Modifier.fillMaxWidth().height(60.dp)) {
        val minV = blocks.minOrNull() ?: 0f
        val maxV = blocks.maxOrNull() ?: 0f
        val lo = minV - 0.1f
        val span = (maxV + 0.05f - lo).coerceAtLeast(0.2f)
        val slot = size.width / count
        val cell = 4.dp.toPx()
        val pitch = cell + 1.dp.toPx()
        val rows = (size.height / pitch).toInt()
        repeat(count) { i ->
            val v = blocks.getOrNull(i)
            val lit = if (v == null) 0 else ((v - lo) / span * rows).roundToInt().coerceIn(1, rows)
            val color = if (maxV > minV && (v == minV || v == maxV)) Amber else Color(0xFF38B4E8)
            for (row in 0 until rows) {
                drawRect(
                    if (row < lit) color.copy(alpha = 0.55f + 0.45f * row / lit) else Color(0xFF1C2228),
                    Offset(i * slot + slot * 0.16f, size.height - (row + 1) * pitch),
                    Size(slot * 0.68f, cell),
                )
            }
        }
    }
}

@Composable
internal fun RtaCurve(sound: ClusterSound) {
    // Real rooms swing far more than the target does. The scale grows with them, so no peak is cut off.
    val range = (sound.rtaDb + sound.targetDb).maxOf(::abs).coerceIn(4f, 12f)
    Canvas(Modifier.fillMaxWidth().height(52.dp)) {
        val mid = size.height / 2f
        fun curve(values: List<Float>): Path {
            val points = values.mapIndexed { i, db ->
                Offset(size.width * i / (values.size - 1).coerceAtLeast(1), (mid - db / range * mid).coerceIn(2f, size.height - 2f))
            }
            return Path().apply {
                moveTo(points.first().x, points.first().y)
                points.zipWithNext { a, b ->
                    val half = (a.x + b.x) / 2f
                    cubicTo(half, a.y, half, b.y, b.x, b.y)
                }
            }
        }
        val measured = curve(sound.rtaDb)
        val glow = Path().apply {
            addPath(measured)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(glow, Brush.verticalGradient(listOf(Ice.copy(alpha = 0.35f), Color.Transparent)))
        if (sound.targetDb.isNotEmpty()) drawPath(curve(sound.targetDb), Muted.copy(alpha = 0.7f), style = Stroke(1.dp.toPx()))
        drawPath(measured, Ice, style = Stroke(2.dp.toPx()))
    }
}
