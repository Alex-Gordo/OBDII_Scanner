package dev.is300h.obd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.is300h.obd.sensors.SensorBoard
import dev.is300h.obd.sensors.SensorRow
import dev.is300h.obd.sensors.SensorStatus

/** Background and text colour of a verdict. The word is always there too, for those who cannot tell the colours apart. */
internal val SensorStatus.colors: Pair<Color, Color>?
    get() = when (this) {
        SensorStatus.OK -> Color(0xFF2E7D32) to Color.White
        SensorStatus.WATCH -> Color(0xFFF9A825) to Color.Black
        SensorStatus.BAD -> Color(0xFFC62828) to Color.White
        SensorStatus.NO_LIMIT -> null
    }

/** What needs attention, before the long list. */
@Composable
internal fun SensorSummary(board: SensorBoard) = Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val problems = listOf(SensorStatus.BAD, SensorStatus.WATCH).map { it to board.rows(it) }.filter { it.second.isNotEmpty() }
    problems.forEach { (status, rows) ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            StatusChip(status)
            Text(rows.joinToString { it.name })
        }
    }
    val fine = board.rows(SensorStatus.OK).size
    if (problems.isEmpty() && fine > 0) Text("Nothing is outside a known limit.")
    Text("$fine values are within a known limit.", style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun SensorLine(row: SensorRow) {
    Card(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(row.name, Modifier.weight(1f))
                Text(row.shown, fontWeight = FontWeight.SemiBold)
                StatusChip(row.status)
            }
            row.note?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun StatusChip(status: SensorStatus) {
    val (back, front) = status.colors ?: return
    Text(
        status.label,
        color = front,
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.background(back, RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
