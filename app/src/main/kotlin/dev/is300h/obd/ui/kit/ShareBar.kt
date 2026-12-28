package dev.is300h.obd.ui.kit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.EvGreen
import kotlin.math.roundToInt

private const val CELLS = 24

/** A share as a row of slanted cells, like the power bar under the dial. */
@Composable
internal fun ShareBar(share: Float) = Canvas(Modifier.fillMaxWidth().height(16.dp)) {
    val pitch = size.width / CELLS
    val lean = size.height * 0.35f
    val lit = (share.coerceIn(0f, 1f) * CELLS).roundToInt()
    repeat(CELLS) { i ->
        val cell = Path().apply {
            moveTo(i * pitch + lean, 0f)
            lineTo((i + 1) * pitch - 3.dp.toPx() + lean * 0.4f, 0f)
            lineTo((i + 1) * pitch - 3.dp.toPx() - lean * 0.6f, size.height)
            lineTo(i * pitch, size.height)
            close()
        }
        drawPath(cell, if (i < lit) EvGreen else Color(0xFF252B32))
    }
}
