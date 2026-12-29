package dev.is300h.obd.ui

import androidx.compose.ui.geometry.Offset
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.sensors.SensorStatus
import dev.is300h.obd.ui.energy.EnergySentences

/** One text of a page, where it starts and where it ends. */
internal class Line(val text: String, val at: Offset, val right: Float)

/** Labels and units must stay exactly where they are, and be there in every frame. */
internal fun moves(before: List<Line>, after: List<Line>): List<String> {
    val now = labels(after)
    // A word or verdict in front of a number may change, but it ends at the same place in its row.
    val ends = ends(before)
    val shifted = ends(after).filter { (row, right) -> right != (ends[row] ?: right) }.map { "the word in front of a number at ${it.key} sideways" }
    return shifted + labels(before).flatMap { (text, places) ->
        val there = now[text] ?: return@flatMap listOf("'$text' goes away")
        // The engine speed has no unit while it says OFF.
        if (there.size != places.size) return@flatMap emptyList()
        places.zip(there).filter { (a, b) -> a != b }.map { (a, b) -> "'$text' ${if (a.y != b.y) "up or down" else "sideways"}" }
    }
}

private fun ends(lines: List<Line>) = lines.filter { it.text in ending }.associate { it.at.y to it.right }

/** Where every text without a number is. Values, verdicts and the sentences that name them are what may change. */
private fun labels(lines: List<Line>) =
    lines.filter { it.text.isNotBlank() && (it.text.none(Char::isDigit) || name.matches(it.text)) && it.text !in changing }.groupBy({ it.text }, { it.at })

/** These have a number in their name. */
private val name = Regex("(MG|INVERTER |BATTERY )[0-9].*|Motor MG2")

private val ending = SensorStatus.entries.map { it.label }.filter { it.isNotEmpty() } + VoltageDiff.Band.entries.map(VoltageDiff::label) +
    listOf("charging", "supplying", "braking", "driving")

private val changing = EnergySentences + ending +
    listOf("—", "— kW", "OFF", "EV", "ELECTRIC", "ENGINE", "HYBRID", "CHARGING", "RECOVERING", "READY", "POWER", "GOING IN", "COMING OUT")
