package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.sensors.SensorBoard
import dev.is300h.obd.sensors.SensorRow
import dev.is300h.obd.sensors.SensorStatus
import dev.is300h.obd.ui.kit.Verdict
import kotlinx.coroutines.flow.first

/** What needs attention, before the long list. */
@Composable
internal fun SensorSummary(board: SensorBoard) {
    val problems = listOf(SensorStatus.BAD, SensorStatus.WATCH).map { it to board.rows(it) }.filter { it.second.isNotEmpty() }
    val fine = board.rows(SensorStatus.OK).size
    val note = "Values within a known limit: $fine"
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
