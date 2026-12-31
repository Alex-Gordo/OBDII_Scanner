package dev.is300h.obd.cartest

import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.SupportList
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles

/** A file of "Test my car", read back: what the car answered to each question, and when. */
class CarRecording private constructor(val profile: VehicleProfile, private val lines: List<Line>) {
    private class Line(val ms: Long, val question: String, val reply: String)

    private val byQuestion = lines.groupBy { it.question }

    val endMs: Long = lines.last().ms

    /** Shortly before the car first moves, because the test begins with minutes of standing still. */
    val startMs: Long = (lines.firstOrNull { it.question == SPEED && (speed(it) ?: 0.0) > 0.0 }?.ms?.minus(LEAD_MS) ?: 0L)
        .coerceAtLeast(lines.first().ms)

    /**
     * How long a reply stands for the present. While driving, the test asks everything it repeats in up to about
     * 20 turns, and each turn asks for the speed once.
     */
    private val holdMs: Long = byQuestion[SPEED].orEmpty().zipWithNext { a, b -> b.ms - a.ms }.sorted()
        .let { turns -> turns.getOrElse(turns.size / 2) { 0 } * HOLD_TURNS }.coerceIn(SHORTEST_HOLD_MS, LONGEST_HOLD_MS)

    /**
     * The newest reply up to [ms], with \r between its lines. Null when this was not asked by then or too long ago,
     * or when the car or the adapter was silent at that moment.
     */
    fun reply(ms: Long, address: String, request: String): String? {
        val question = "$address,$request"
        val newest = byQuestion[question]?.newest(ms) ?: return null
        return newest.reply.takeUnless { silent(ms) || (ms - newest.ms > holdMs && question !in LASTING) }
    }

    /** Engine speed and speed are asked in every turn. Without them an older reply says nothing about this moment. */
    private fun silent(ms: Long): Boolean {
        val heard = lines.newest(ms) ?: return true
        if (ms - heard.ms > GAP_MS) return true
        return listOf(RPM, SPEED).all { question -> byQuestion[question]?.newest(ms)?.reply?.let(ElmText::isNoData) ?: true }
    }

    private fun List<Line>.newest(ms: Long): Line? {
        val after = binarySearch { if (it.ms <= ms) -1 else 1 }.inv()
        return getOrNull(after - 1)
    }

    companion object {
        private const val RPM = "7DF,010C"
        private const val SPEED = "7DF,010D"
        private const val LEAD_MS = 10_000L

        /** A slow adapter needs many seconds for one turn. A longer hole means that it was away. */
        private const val GAP_MS = 20_000L
        private const val HOLD_TURNS = 30
        private const val SHORTEST_HOLD_MS = 60_000L
        private const val LONGEST_HOLD_MS = 180_000L

        /**
         * Asked once, mostly while parked, and still true at the end of the drive: the lists of readings, the engine
         * light, fuel level, distances and warm-ups since the codes, the OBD standard, the kind of fuel, and the odometer.
         */
        private val LASTING = (SupportList.ALL + listOf(0x01, 0x1C, 0x21, 0x2F, 0x30, 0x31, 0x51, 0xA6))
            .map { "7DF,01${Fmt.hexByte(it)}" }.toSet()
        private const val CAR = "# Car profile: "
        private const val UNFINISHED = "|UNFINISHED"

        /** Null when [text] is not such a file, or holds no reply. A cut or damaged line is left out. */
        fun parse(text: String): CarRecording? {
            if (!text.trimStart('\uFEFF').startsWith("# Test my car, format 1")) return null
            var car = VehicleProfiles.GENERIC
            val lines = text.lineSequence().mapNotNull { line ->
                if (line.startsWith(CAR)) car = VehicleProfiles.ALL.firstOrNull { it.displayName == line.removePrefix(CAR).trim() } ?: car
                if (line.startsWith("#")) null else read(line.trim())
            }.toList()
            // The clock of the phone may have been set back during the drive.
            return if (lines.isEmpty()) null else CarRecording(car, lines.sortedBy { it.ms })
        }

        private fun read(line: String): Line? {
            val parts = line.split(',', limit = 4)
            val seconds = parts[0].toDoubleOrNull()?.takeIf { it in 0.0..MAX_S } ?: return null
            if (parts.size < 4 || parts[3].isEmpty() || parts[3].endsWith(UNFINISHED)) return null
            return Line((seconds * 1000).toLong(), "${parts[1]},${parts[2]}", parts[3].replace(">", "").replace('|', '\r'))
        }

        private const val MAX_S = 7 * 86_400.0

        private fun speed(line: Line): Double? = Mode01Decoder.decodeFromRaw(Mode01Decoder.SPEED_PID, line.reply)
    }
}
