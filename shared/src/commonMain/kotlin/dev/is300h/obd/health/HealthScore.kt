package dev.is300h.obd.health

import dev.is300h.obd.elm.Fmt
import kotlin.math.max
import kotlin.math.min

object HealthScore {
    const val NOT_ENOUGH_DATA =
        "Not enough data for a score. The test needs block voltages at rest and while the battery drives the car hard."

    /**
     * Current out of the pack that counts as load, about 4.6 kW. The air conditioning of a parked
     * car stays below it. Without this, a test done standing still would earn a good score.
     */
    const val MIN_LOAD_A = 20.0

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
                if (loadRel == null) add("Load delta missing — no block voltages at ${MIN_LOAD_A.toInt()} A or more. Accelerate harder or check hybrid PIDs")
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
