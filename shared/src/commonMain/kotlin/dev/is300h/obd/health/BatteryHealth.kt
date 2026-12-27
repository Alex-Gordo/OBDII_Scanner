package dev.is300h.obd.health

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.HybridSnapshot
import kotlin.math.max
import kotlin.math.min

/**
 * Guided HV battery health test, similar in spirit to Dr. Prius "full battery test".
 *
 * The driver is told to accelerate hard, then stop, while the app records block
 * voltages at rest and under load. The score is a simple local heuristic — not a
 * Toyota diagnosis. Hybrid PIDs remain community-sourced.
 */
enum class HealthPhase { IDLE, REST_BEFORE, LOAD, REST_AFTER, DONE }

data class HealthSample(
    val timestampMs: Long,
    val phase: HealthPhase,
    val blockVolts: List<Double>,
    val minV: Double?,
    val maxV: Double?,
    val deltaV: Double?,
    val packCurrentA: Double?,
    val socPercent: Double?,
    val maxTempC: Double?,
)

data class BatteryHealthReport(
    val id: String,
    val timestampMs: Long,
    val profileId: String,
    val restMinV: Double?,
    val restMaxV: Double?,
    val restDeltaV: Double?,
    val loadMinV: Double?,
    val loadMaxV: Double?,
    val loadDeltaV: Double?,
    val restAfterDeltaV: Double?,
    /** Null when the test did not record enough to judge the pack. */
    val score: Int?,
    val notes: List<String>,
    val restBlocks: List<Double> = emptyList(),
    val loadBlocks: List<Double> = emptyList(),
    /** Recorded on the demo adapter. Never saved with real reports. */
    val demo: Boolean = false,
)

object HealthScore {
    const val NOT_ENOUGH_DATA =
        "Not enough data for a score. The test needs block voltages both at rest and under load."

    /**
     * Null unless both the rest and the load delta were measured: a missing
     * reading says nothing about the pack, so it must not cost or earn points.
     *
     * Start at 100. Penalise rest delta, load delta, and extra sag under load.
     * Relative delta (delta / mean) is used so IS ~14 V pairs and ES mixed
     * 16/32 V sense blocks can be compared more fairly.
     */
    fun compute(
        restDeltaV: Double?,
        loadDeltaV: Double?,
        restMeanV: Double?,
        loadMeanV: Double?,
        maxTempC: Double?,
    ): Pair<Int?, List<String>> {
        val restRel = relative(restDeltaV, restMeanV)
        val loadRel = relative(loadDeltaV, loadMeanV)
        if (restRel == null || loadRel == null) {
            return null to buildList {
                add(NOT_ENOUGH_DATA)
                if (restRel == null) add("Rest delta missing")
                if (loadRel == null) add("Load delta missing — accelerate harder or check hybrid PIDs")
            }
        }
        var score = 100.0
        val notes = mutableListOf<String>()
        val restPenalty = min(30.0, restRel / 0.02 * 15.0)
        score -= restPenalty
        notes += "Rest relative delta ${Fmt.fixed(restRel * 100, 2)}% (−${Fmt.fixed(restPenalty, 0)})"
        val loadPenalty = min(40.0, loadRel / 0.04 * 20.0)
        score -= loadPenalty
        notes += "Load relative delta ${Fmt.fixed(loadRel * 100, 2)}% (−${Fmt.fixed(loadPenalty, 0)})"
        if (loadRel > restRel * 1.8) {
            score -= 10
            notes += "Load delta grew sharply versus rest (−10)"
        }
        if (maxTempC != null && maxTempC >= 45.0) {
            val penalty = min(15.0, (maxTempC - 45.0) * 1.5)
            score -= penalty
            notes += "Max pack temp ${Fmt.fixed(maxTempC, 1)} °C (−${Fmt.fixed(penalty, 0)})"
        }
        notes += outlook(score.toInt(), restDeltaV, loadDeltaV)
        notes += "Score is a local heuristic, not a dealer diagnosis. PIDs are community-sourced."
        return max(0, min(100, score.toInt())) to notes
    }

    /**
     * Short pack outlook inspired by Dr. Prius life-expectancy language.
     * This is a local band, not a remaining-years prediction.
     */
    fun outlook(score: Int, restDeltaV: Double?, loadDeltaV: Double?): String {
        return when (band(score, restDeltaV, loadDeltaV)) {
            HealthBand.GOOD ->
                "Outlook: typical community band (pair delta often near 0.1–0.2 V)."
            HealthBand.WATCH ->
                "Outlook: watch band. Recheck after a few trips; community notes treat ~0.3 V as a watch line."
            HealthBand.CHECK ->
                "Outlook: elevated delta or score. Have a hybrid shop inspect the pack; this app cannot certify remaining life."
        }
    }

    fun band(score: Int, restDeltaV: Double?, loadDeltaV: Double?): HealthBand {
        val load = loadDeltaV ?: restDeltaV
        return when {
            score >= 85 && (load == null || load <= 0.20) -> HealthBand.GOOD
            score >= 70 && (load == null || load <= 0.30) -> HealthBand.WATCH
            else -> HealthBand.CHECK
        }
    }

    private fun relative(delta: Double?, mean: Double?): Double? {
        if (delta == null || mean == null || mean <= 0.0) return null
        return delta / mean
    }
}

class BatteryHealthSession {
    var phase: HealthPhase = HealthPhase.IDLE
        private set
    private val samples = mutableListOf<HealthSample>()

    val recorded: List<HealthSample> get() = samples.toList()

    fun start() {
        samples.clear()
        phase = HealthPhase.REST_BEFORE
    }

    /** Drop an unfinished test, so readings from two connections are never mixed. */
    fun cancel() {
        samples.clear()
        phase = HealthPhase.IDLE
    }

    fun advance() {
        phase = when (phase) {
            HealthPhase.IDLE -> HealthPhase.REST_BEFORE
            HealthPhase.REST_BEFORE -> HealthPhase.LOAD
            HealthPhase.LOAD -> HealthPhase.REST_AFTER
            HealthPhase.REST_AFTER -> HealthPhase.DONE
            HealthPhase.DONE -> HealthPhase.DONE
        }
    }

    fun instruction(): String = when (phase) {
        HealthPhase.IDLE -> "Park safely. Start the guided test when ready."
        HealthPhase.REST_BEFORE -> "Stay stopped in READY. Recording rest voltages."
        HealthPhase.LOAD -> "When safe, accelerate hard, then stop. Recording under load."
        HealthPhase.REST_AFTER -> "Stay stopped. Recording rest voltages after the load."
        HealthPhase.DONE -> "Test complete. Save the report."
    }

    fun record(nowMs: Long, hybrid: HybridSnapshot) {
        if (phase == HealthPhase.IDLE || phase == HealthPhase.DONE) return
        samples += HealthSample(
            timestampMs = nowMs,
            phase = phase,
            blockVolts = hybrid.blockVolts,
            minV = hybrid.minBlockV,
            maxV = hybrid.maxBlockV,
            deltaV = hybrid.deltaBlockV,
            packCurrentA = hybrid.packCurrentA,
            socPercent = hybrid.socPercent,
            maxTempC = hybrid.temperaturesC.maxOfOrNull { it.celsius },
        )
    }

    fun buildReport(id: String, nowMs: Long, profileId: String, demo: Boolean = false): BatteryHealthReport {
        val rest = samples.filter { it.phase == HealthPhase.REST_BEFORE }
        val load = samples.filter { it.phase == HealthPhase.LOAD }
        val after = samples.filter { it.phase == HealthPhase.REST_AFTER }
        val restDelta = rest.mapNotNull { it.deltaV }.maxOrNull()
        val loadDelta = load.mapNotNull { it.deltaV }.maxOrNull()
        val afterDelta = after.mapNotNull { it.deltaV }.maxOrNull()
        val restMean = rest.flatMap { it.blockVolts }.averageOrNull()
        val loadMean = load.flatMap { it.blockVolts }.averageOrNull()
        val maxTemp = samples.mapNotNull { it.maxTempC }.maxOrNull()
        val (score, notes) = HealthScore.compute(restDelta, loadDelta, restMean, loadMean, maxTemp)
        return BatteryHealthReport(
            id = id,
            timestampMs = nowMs,
            profileId = profileId,
            restMinV = rest.mapNotNull { it.minV }.minOrNull(),
            restMaxV = rest.mapNotNull { it.maxV }.maxOrNull(),
            restDeltaV = restDelta,
            loadMinV = load.mapNotNull { it.minV }.minOrNull(),
            loadMaxV = load.mapNotNull { it.maxV }.maxOrNull(),
            loadDeltaV = loadDelta,
            restAfterDeltaV = afterDelta,
            score = score,
            notes = notes,
            restBlocks = rest.lastOrNull()?.blockVolts.orEmpty(),
            loadBlocks = load.maxByOrNull { it.deltaV ?: 0.0 }?.blockVolts.orEmpty(),
            demo = demo,
        )
    }

    private fun List<Double>.averageOrNull(): Double? =
        if (isEmpty()) null else average()
}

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
