package dev.is300h.obd.ui.audio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.RtaBand

@Composable
internal fun RtaChart(current: List<RtaBand>, previous: List<RtaBand>?, target: List<RtaBand>) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val tertiary = MaterialTheme.colorScheme.tertiary
    Canvas(Modifier.fillMaxWidth().height(160.dp)) {
        if (current.isEmpty()) return@Canvas
        val minDb = -12.0
        val maxDb = 12.0
        val barW = size.width / current.size
        fun y(db: Double): Float {
            val t = ((db - minDb) / (maxDb - minDb)).coerceIn(0.0, 1.0)
            return size.height * (1f - t.toFloat())
        }
        previous?.forEachIndexed { index, band ->
            val top = y(band.db)
            drawRect(outline, Offset(index * barW + 1f, top), Size(barW - 2f, size.height - top))
        }
        current.forEachIndexed { index, band ->
            val top = y(band.db)
            drawRect(primary, Offset(index * barW + barW * 0.25f, top), Size(barW * 0.5f, size.height - top))
        }
        target.forEachIndexed { index, band ->
            if (index < current.size) {
                val yy = y(band.db)
                drawLine(tertiary, Offset(index * barW, yy), Offset((index + 1) * barW, yy), strokeWidth = 2f)
            }
        }
    }
}
