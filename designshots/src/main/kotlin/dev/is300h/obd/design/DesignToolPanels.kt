package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp

@Composable
internal fun Battery(look: DesignLook) {
    val min = DemoData.blocks.min()
    val max = DemoData.blocks.max()
    Metric(look, "Health score", "86")
    Metric(look, "Block delta", "${"%.2f".format(max - min)} V")
    Spacer(Modifier.height(8.dp))
    Canvas(Modifier.fillMaxWidth().height(180.dp).background(look.colors.surfaceVariant)) {
        val barW = size.width / DemoData.blocks.size
        DemoData.blocks.forEachIndexed { index, volts ->
            val h = ((volts - 14.2) / 0.4 * size.height).toFloat().coerceIn(8f, size.height)
            drawRect(
                color = if (volts == min || volts == max) look.warning else look.accent,
                topLeft = Offset(index * barW + 4f, size.height - h),
                size = Size(barW - 8f, h),
            )
        }
    }
    Text("Min ${"%.2f".format(min)} V · max ${"%.2f".format(max)} V", style = MaterialTheme.typography.bodyMedium)
    Text("Guided rest / load test · demo", style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun Audio(look: DesignLook) {
    Metric(look, "Stage", "Stage 1 · HU only")
    Metric(look, "Target", "Rock/metal punchy")
    Spacer(Modifier.height(8.dp))
    Canvas(Modifier.fillMaxWidth().height(150.dp).background(look.colors.surface)) {
        val barW = size.width / DemoData.rta.size
        DemoData.rta.forEachIndexed { index, db ->
            val mid = size.height / 2f
            val h = (db / 6.0 * mid).toFloat()
            val top = if (h >= 0) mid - h else mid
            drawRect(look.accent, Offset(index * barW + 6f, top), Size(barW - 12f, kotlin.math.abs(h).coerceAtLeast(3f)))
        }
        drawLine(look.gauge, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)
    }
    Metric(look, "Advice", "Bass -1, Mid 0, Treble +1")
    Text("Phone mic is uncalibrated. Stage 1 stays on head-unit controls.", style = MaterialTheme.typography.bodyMedium)
}

@Composable
internal fun Alerts(look: DesignLook) {
    DemoData.alerts.forEachIndexed { index, line ->
        val color = if (index < 2) look.warning else look.accent
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .background(look.colors.surface, MaterialTheme.shapes.medium)
                .padding(14.dp),
        ) {
            Text(line, color = color, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Metric(look, "Used-car check", "MIL off · readiness complete")
    Metric(look, "Distance since clear", "1840 km")
}
