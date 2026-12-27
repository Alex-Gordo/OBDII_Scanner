package dev.is300h.obd.health

object HealthReportCodec {
    fun encode(report: BatteryHealthReport): String = listOf(
        report.id,
        report.timestampMs.toString(),
        report.profileId,
        report.score?.toString() ?: "",
        num(report.restMinV),
        num(report.restMaxV),
        num(report.restDeltaV),
        num(report.loadMinV),
        num(report.loadMaxV),
        num(report.loadDeltaV),
        num(report.restAfterDeltaV),
        report.restBlocks.joinToString(";") { num(it) },
        report.loadBlocks.joinToString(";") { num(it) },
        report.notes.joinToString(" | ").replace(',', ';'),
    ).joinToString(",")

    fun decode(line: String): BatteryHealthReport? {
        val p = splitCsv(line)
        if (p.size < 11) return null
        return BatteryHealthReport(
            id = p[0],
            timestampMs = p[1].toLongOrNull() ?: return null,
            profileId = p[2],
            // Older versions gave a score even when a delta was never measured.
            score = p[3].toIntOrNull()?.takeIf { p[6].toDoubleOrNull() != null && p[9].toDoubleOrNull() != null },
            restMinV = p[4].toDoubleOrNull(),
            restMaxV = p[5].toDoubleOrNull(),
            restDeltaV = p[6].toDoubleOrNull(),
            loadMinV = p[7].toDoubleOrNull(),
            loadMaxV = p[8].toDoubleOrNull(),
            loadDeltaV = p[9].toDoubleOrNull(),
            restAfterDeltaV = p[10].toDoubleOrNull(),
            restBlocks = p.getOrNull(11)?.split(';')?.mapNotNull { it.toDoubleOrNull() }.orEmpty(),
            loadBlocks = p.getOrNull(12)?.split(';')?.mapNotNull { it.toDoubleOrNull() }.orEmpty(),
            notes = p.getOrNull(13)?.split(" | ").orEmpty(),
        )
    }

    fun header(): String =
        "id,timestamp_ms,profile,score,rest_min,rest_max,rest_delta,load_min,load_max,load_delta,rest_after_delta,rest_blocks,load_blocks,notes"

    fun compare(a: BatteryHealthReport, b: BatteryHealthReport): String = buildString {
        appendLine("Compare ${a.id} (${a.profileId}, score ${a.score ?: "—"}) vs ${b.id} (${b.profileId}, score ${b.score ?: "—"})")
        appendLine("Score delta: ${if (a.score != null && b.score != null) b.score - a.score else "—"}")
        appendLine("Rest delta V: ${num(a.restDeltaV)} → ${num(b.restDeltaV)}")
        appendLine("Load delta V: ${num(a.loadDeltaV)} → ${num(b.loadDeltaV)}")
        if (a.profileId != b.profileId) {
            appendLine("Profiles differ. Compare relative trends, not raw block voltages.")
        }
    }

    private fun num(v: Double?): String = v?.let { ((kotlin.math.round(it * 1000.0)) / 1000.0).toString() } ?: ""

    private fun splitCsv(line: String): List<String> = line.split(',')
}
