package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

/** EV state and the charge / eco / power bar at the foot of the portrait dashboard. */
@Composable
internal fun PowerPod(reading: ClusterReading, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val font = LocalClusterFont.current
    Canvas(modifier) { drawPod(reading, measurer, font) }
}

internal fun DrawScope.drawPod(reading: ClusterReading, measurer: TextMeasurer, font: FontFamily) {
    val w = size.width
    val h = size.height
    val edge = podEdge(w, h)
    val fill = Path().apply {
        addPath(edge)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
    drawPath(fill, Brush.verticalGradient(listOf(Color(0xFF151A21), Color(0xFF080B0F))))
    drawPath(edge, Brush.verticalGradient(listOf(Color(0xFF79828B), Color(0xFF2B3138))), style = Stroke(1.5.dp.toPx()))

    fun text(value: String, style: TextStyle, x: Float, y: Float, alpha: Float = 1f) {
        val layout = measurer.measure(value, style, maxLines = 1, softWrap = false)
        drawText(layout, topLeft = Offset(x - layout.size.width / 2f, y - layout.size.height / 2f), alpha = alpha)
    }
    val mode = driveModeLabel(reading)
    val tint = modeColor(mode)
    val leftX = w * 0.215f
    drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.22f), Color.Transparent), Offset(leftX, h * 0.34f), h * 0.5f), h * 0.5f, Offset(leftX, h * 0.34f))
    text(mode, TextStyle(color = tint, fontSize = gaugeText(if (mode.length > 3) 18f else 25f), fontFamily = font, fontWeight = FontWeight.Bold), leftX, h * 0.34f)
    val engine = if (!reading.rpmKnown) "ENGINE —" else if (reading.ev) "ENGINE OFF" else "ENGINE ON"
    text(engine, TextStyle(color = Muted, fontSize = gaugeText(11f)), leftX, h * 0.66f)
    drawLine(Color(0xFF353C44), Offset(w * 0.335f, h * 0.18f), Offset(w * 0.335f, h * 0.80f), 1.dp.toPx())

    drawPowerBar(reading.packKw, w * 0.375f, w * 0.885f, measurer)
}

/** Raised middle, sloping shoulders, flat feet. */
private fun podEdge(w: Float, h: Float): Path {
    val lip = h * 0.72f
    return Path().apply {
        moveTo(0f, lip)
        quadraticTo(w * 0.030f, lip, w * 0.050f, lip * 0.80f)
        lineTo(w * 0.095f, h * 0.12f)
        quadraticTo(w * 0.110f, 0f, w * 0.150f, 0f)
        lineTo(w * 0.850f, 0f)
        quadraticTo(w * 0.890f, 0f, w * 0.905f, h * 0.12f)
        lineTo(w * 0.950f, lip * 0.80f)
        quadraticTo(w * 0.970f, lip, w, lip)
    }
}
