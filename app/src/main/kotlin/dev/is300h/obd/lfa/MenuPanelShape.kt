package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawPanel(landscape: Boolean) {
    val fill = Brush.verticalGradient(listOf(Color(0xFF13181D), Color(0xFF0A0D11)))
    val rim = Brush.verticalGradient(listOf(Color(0xFF3A424A), Color(0xFF8B949C), Color(0xFF3A424A)))
    val edge = Path()
    if (landscape) {
        // The right edge bends around the dial.
        val bend = 40.dp.toPx()
        edge.moveTo(size.width, 0f)
        edge.quadraticTo(size.width - bend, size.height / 2f, size.width, size.height)
        val body = Path().apply {
            addPath(edge)
            lineTo(0f, size.height)
            lineTo(0f, 0f)
            close()
        }
        drawPath(body, fill)
        drawPath(edge, rim, style = Stroke(2.dp.toPx()))
    } else {
        val dip = 16.dp.toPx()
        edge.moveTo(0f, 0f)
        edge.quadraticTo(size.width / 2f, dip, size.width, 0f)
        val body = Path().apply {
            addPath(edge)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(body, fill)
        drawPath(edge, Brush.horizontalGradient(listOf(Color(0xFF2B3138), Color(0xFF8B949C), Color(0xFF2B3138))), style = Stroke(1.5.dp.toPx()))
    }
}
