package dev.is300h.obd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Card
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.KeptLines
import dev.is300h.obd.lfa.KeptWidth
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Line
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.sensors.SensorBoard
import dev.is300h.obd.sensors.SensorRow
import dev.is300h.obd.sensors.SensorStatus
import dev.is300h.obd.ui.kit.NoTag
import dev.is300h.obd.ui.kit.StatusTag
import dev.is300h.obd.ui.kit.Verdict
import kotlinx.coroutines.flow.first

/** Text colour of a verdict. The word is always there too, for those who cannot tell the colours apart. */
internal val SensorStatus.tint: Color?
    get() = when (this) {
        SensorStatus.OK -> EvGreen
        SensorStatus.WATCH -> Amber
        SensorStatus.BAD -> Hot
        SensorStatus.NO_LIMIT -> null
    }

/** What needs attention, before the long list. */
@Composable
internal fun SensorSummary(board: SensorBoard) {
    val problems = listOf(SensorStatus.BAD, SensorStatus.WATCH).map { it to board.rows(it) }.filter { it.second.isNotEmpty() }
    val fine = board.rows(SensorStatus.OK).size
    val note = "$fine values are within a known limit."
    val worst = problems.firstOrNull()?.first?.tint
    val text = when {
        worst != null -> problems.let(::naming)
        fine > 0 -> "Nothing is outside a known limit."
        else -> "Waiting for the first readings."
    }
    Verdict(if (worst == null) LfaIcon.SENSORS else LfaIcon.ALERT, worst ?: if (fine > 0) EvGreen else Muted, text, note, live = true)
}

/** Names the first two problems, the worst first, and counts the rest. All of them are in the list below. */
private fun naming(problems: List<Pair<SensorStatus, List<SensorRow>>>): String {
    var room = 2
    val named = problems.mapNotNull { (status, rows) ->
        val names = rows.take(room).map { it.name }
        room -= names.size
        if (names.isEmpty()) null else "${status.label}: ${names.joinToString()}"
    }
    val more = problems.sumOf { it.second.size } - 2
    return named.joinToString(". ") + if (more > 0) " and $more more" else ""
}

/** One value. The rows of a section share one tile, so only the [first] and [last] have round corners. */
@Composable
internal fun SensorLine(row: SensorRow, first: Boolean, last: Boolean) {
    val top = if (first) 8.dp else 0.dp
    val bottom = if (last) 8.dp else 0.dp
    Column(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}
            .clip(RoundedCornerShape(top, top, bottom, bottom)).background(Card)
            .drawBehind { if (!last) drawLine(Line, Offset(12.dp.toPx(), size.height), Offset(size.width, size.height), 1.dp.toPx()) }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            KeptLines(row.name, row.name, Modifier.weight(1f), Silver, 15.sp)
            row.status.tint?.let { StatusTag(row.status.label, it) } ?: NoTag()
            KeptWidth(row.name) {
                Text(row.shown, color = if (row.value == null) Muted else Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        KeptLines(row.name, row.note, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)
    }
}
