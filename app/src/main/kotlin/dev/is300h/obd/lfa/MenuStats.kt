package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val Card = Color(0xFF171C22)

/** A [wide] one holds two numbers. */
internal class Stat(val label: String, val value: String, val unit: String, val tint: Color = Color.White, val wide: Boolean = false)

/** Narrowest tile that fits "2100 r/min" at normal text size. */
private val TileWidth = 98.dp

/** Three tiles to a row, six on a wide page, or two where a small phone or large text would cut the values off. */
@Composable
internal fun StatGrid(vararg stats: Stat) {
    BoxWithConstraints {
        val roomy = maxWidth >= TileWidth * 3 * LocalDensity.current.fontScale + 16.dp
        val columns = if (maxWidth >= 640.dp * LocalDensity.current.fontScale) 6 else 3
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rows = rows(stats.toList(), roomy, columns)
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // The min / max pair needs the room of one and a half cells.
                    row.forEach { StatTile(it, Modifier.weight(if (it.wide) 1.7f else 1f)) }
                    // A last row that is not full keeps the size of the tiles above it.
                    if (row !== rows.first() && row.none { it.wide }) repeat(rows.first().size - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** A pair such as "14.35 / 14.45" gets a row of its own when space is short. */
private fun rows(stats: List<Stat>, roomy: Boolean, columns: Int): List<List<Stat>> {
    if (roomy) return stats.chunked(columns)
    val (wide, plain) = stats.partition { it.wide }
    return plain.chunked(2) + wide.map(::listOf)
}

@Composable
private fun StatTile(stat: Stat, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(6.dp)).background(Card).padding(horizontal = 9.dp, vertical = 6.dp)) {
        Text(stat.label, color = Muted, fontSize = 11.sp, maxLines = 1)
        // The number ends at the unit, so new digits push nothing aside.
        Row(Modifier.fillMaxWidth(), Arrangement.End, Alignment.Bottom) {
            Text(stat.value, color = stat.tint, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
            if (stat.unit.isNotEmpty()) Spacer(Modifier.width(3.dp))
            Text(stat.unit, color = Muted, fontSize = 12.sp, maxLines = 1, softWrap = false)
        }
    }
}
