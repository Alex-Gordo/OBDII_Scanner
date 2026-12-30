package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp

private const val SHARE_BLOCKS = 10

/** Smaller letters than this can not be read while driving. */
private const val MIN_LABEL = 10f

/** The page's name, dots that say where it is among the others, and its numbers. Every page is equally tall. */
@Composable
internal fun InfoFigures(reading: ClusterReading, page: InfoPage, scale: Float, modifier: Modifier = Modifier) =
    Column(modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp * scale)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(if (page == InfoPage.POWER && reading.packKw == null) "${page.title}: no reading" else page.title, 14f * scale, page.tint, FontWeight.Medium)
            Canvas(Modifier.size(38.dp * scale, 7.dp * scale)) {
                InfoPage.entries.forEach { dot ->
                    val x = size.height / 2f + dot.ordinal * (size.width - size.height) / (InfoPage.entries.size - 1)
                    drawCircle(if (dot == page) Silver else Color(0xFF454D56), size.height / 2f, Offset(x, size.height / 2f))
                }
            }
        }
        val height = 41.dp * scale + (19.dp * scale).coerceAtLeast(14.dp)
        if (page == InfoPage.POWER) {
            val measurer = rememberTextMeasurer(cacheSize = 8)
            Canvas(Modifier.fillMaxWidth().height(height)) { drawPowerBar(reading.packKw, size.width * 0.02f, size.width * 0.98f, 12f * scale, measurer) }
        } else {
            Row(Modifier.fillMaxWidth().height(height), Arrangement.spacedBy(4.dp * scale)) {
                figures(page, reading).forEach { FigureCell(it, scale, Modifier.weight(1f)) }
                if (page == InfoPage.ELECTRIC) {
                    Canvas(Modifier.weight(1.1f).height(41.dp * scale)) { drawShare(reading.evShare) }
                }
            }
        }
    }

/** Each number is centred in a column of its own, so a changing one does not move the others. */
@Composable
private fun FigureCell(figure: Figure, scale: Float, modifier: Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Box(Modifier.height(41.dp * scale), Alignment.Center) { Numeral(figure.value, figure.size * scale, figure.tint) }
    Label(figure.unit, 13f * scale)
}

/** Slanted like the speed. It grows with the panel and not with the phone's text size, so it always fits. */
@Composable
internal fun Numeral(text: String, size: Float, color: Color = Silver) = Text(
    text, color = color, fontSize = with(LocalDensity.current) { gaugeText(size) }, maxLines = 1, softWrap = false,
    fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold, style = TextStyle(fontFeatureSettings = EQUAL_DIGITS),
)

@Composable
internal fun Label(text: String, size: Float, color: Color = Muted, weight: FontWeight = FontWeight.Normal) =
    with(LocalDensity.current) {
        val shown = size.coerceAtLeast(MIN_LABEL)
        Text(text, color = color, fontSize = gaugeText(shown), lineHeight = gaugeText(shown * 1.2f), fontWeight = weight, maxLines = 1, softWrap = false)
    }

/** How much of the trip was driven with the engine off, in tenths. */
private fun DrawScope.drawShare(percent: Float?) {
    val lit = (percent ?: 0f) / 100f * SHARE_BLOCKS
    val bar = size.height * 0.36f
    val slant = bar * 0.18f
    val step = (size.width - 2f * slant) / SHARE_BLOCKS
    repeat(SHARE_BLOCKS) { i ->
        val x = slant + i * step
        val block = Path().apply {
            val top = (size.height - bar) / 2f
            moveTo(x + slant, top)
            lineTo(x + step * 0.70f + slant, top)
            lineTo(x + step * 0.70f - slant, top + bar)
            lineTo(x - slant, top + bar)
            close()
        }
        drawPath(block, if (i + 0.5f <= lit) PodGreen else Color(0xFF2A3037))
    }
}
