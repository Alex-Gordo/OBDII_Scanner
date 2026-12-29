package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.min
import kotlin.math.roundToInt

internal fun DrawScope.centered(measurer: TextMeasurer, text: String, style: TextStyle, at: Offset, alpha: Float) {
    val layout = measurer.measure(text, style, maxLines = 1, softWrap = false)
    drawText(layout, topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f), alpha = alpha)
}

internal fun DrawScope.drawReadouts(
    reading: ClusterReading,
    c: Offset,
    r: Float,
    measurer: TextMeasurer,
    font: FontFamily,
    showMode: Boolean,
    alpha: Float,
) {
    fun at(y: Float, x: Float = 0f) = Offset(c.x + r * x, c.y + r * y)
    fun plain(size: Float, color: Color, weight: FontWeight = FontWeight.Normal) =
        TextStyle(color = color, fontSize = (r * size).toSp(), fontWeight = weight, fontFeatureSettings = EQUAL_DIGITS)
    fun slanted(size: Float, color: Color) =
        TextStyle(color = color, fontSize = (r * size).toSp(), fontWeight = FontWeight.Bold, fontFamily = font, fontFeatureSettings = EQUAL_DIGITS)

    if (showMode) {
        val mode = driveModeLabel(reading)
        centered(measurer, mode, slanted(0.080f, modeColor(mode)), at(-0.315f), alpha)
    }
    centered(measurer, reading.speedText, slanted(0.345f, Color.White), at(-0.10f), alpha)
    centered(measurer, "km/h", plain(0.070f, Muted), at(0.085f), alpha)

    val gear = reading.gear
    listOf("R", "N", "D").forEachIndexed { i, mark ->
        val lit = gear.startsWith(mark)
        centered(measurer, mark, plain(0.056f, if (lit) Color.White else Color(0xFF5C646B), FontWeight.Medium), at(0.195f, (i - 1) * 0.075f), alpha)
    }
    val box = Size(r * 0.215f, r * 0.135f)
    val corner = CornerRadius(r * 0.022f)
    val origin = Offset(c.x - box.width / 2f, c.y + r * 0.240f)
    drawRoundRect(Color(0xFF1A2026), origin, box, corner, alpha = alpha)
    drawRoundRect(
        Brush.verticalGradient(listOf(Color(0xFFB9BEC3), Color(0xFF4B5157)), origin.y, origin.y + box.height),
        origin, box, corner, style = Stroke(r * 0.007f), alpha = alpha,
    )
    centered(measurer, gear, slanted(0.115f, Color.White), at(0.3075f), alpha)
    // The car does not report an odometer, so a live drive leaves this line out.
    reading.odometerKm?.let {
        centered(measurer, "${it.roundToInt()} km", plain(0.060f, Silver, FontWeight.Medium), at(0.440f), alpha)
    }
    centered(measurer, "×1000 r/min", plain(0.050f, Muted), at(0.700f), alpha)
}
