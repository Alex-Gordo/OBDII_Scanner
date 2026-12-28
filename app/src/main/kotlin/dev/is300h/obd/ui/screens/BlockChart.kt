package dev.is300h.obd.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

@Composable
internal fun BlockChart(values: List<Double>) {
    val max = (values.maxOrNull() ?: 1.0).coerceAtLeast(1.0)
    val min = values.minOrNull() ?: 0.0
    val barColor = MaterialTheme.colorScheme.primary
    val lowColor = MaterialTheme.colorScheme.error
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        val gap = 6f
        val barWidth = ((size.width - gap * (values.size + 1)) / values.size).coerceAtLeast(4f)
        values.forEachIndexed { i, v ->
            val h = (v / max * size.height).toFloat()
            val x = gap + i * (barWidth + gap)
            drawRect(
                color = if (v == min && values.size > 1) lowColor else barColor,
                topLeft = Offset(x, size.height - h),
                size = Size(barWidth, h),
            )
        }
    }
}
