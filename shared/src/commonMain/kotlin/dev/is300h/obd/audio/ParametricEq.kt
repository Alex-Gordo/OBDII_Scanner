package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt
import kotlin.math.abs

data class EqFilter(
    val hz: Double,
    val gainDb: Double,
    val q: Double,
)

/**
 * Suggests up to [maxFilters] parametric cuts/boosts from the RTA error.
 * Cuts are preferred: a boost is proposed only when a band is more than 3 dB low
 * and no nearby cut already covers it. This is a proposal for an external DSP.
 * The factory Lexus head unit cannot accept these filters.
 */
object ParametricEq {
    fun propose(
        measured: List<RtaBand>,
        target: List<RtaBand>,
        maxFilters: Int = 10,
    ): List<EqFilter> {
        val errors = measured.mapNotNull { band ->
            val want = target.firstOrNull { it.centerHz == band.centerHz }?.db ?: return@mapNotNull null
            Triple(band.centerHz, band.db - want, band)
        }
        val cuts = errors.filter { it.second >= 1.5 }.sortedByDescending { it.second }
        val boosts = errors.filter { it.second <= -3.0 }.sortedBy { it.second }
        val chosen = mutableListOf<EqFilter>()
        fun overlaps(hz: Double): Boolean = chosen.any { abs(kotlin.math.ln(it.hz / hz)) < 0.35 }
        for ((hz, error, _) in cuts) {
            if (chosen.size >= maxFilters) break
            if (overlaps(hz)) continue
            chosen += EqFilter(hz, gainDb = -error.coerceAtMost(6.0), q = 1.4)
        }
        for ((hz, error, _) in boosts) {
            if (chosen.size >= maxFilters) break
            if (overlaps(hz)) continue
            chosen += EqFilter(hz, gainDb = (-error).coerceAtMost(3.0), q = 1.0)
        }
        return chosen.sortedBy { it.hz }
    }

    fun exportText(filters: List<EqFilter>): String = buildString {
        appendLine("Parametric EQ proposal (external DSP only)")
        appendLine("Cuts preferred. Factory Lexus head unit cannot load these filters.")
        if (filters.isEmpty()) {
            appendLine("No filter above the threshold.")
        } else {
            filters.forEachIndexed { index, filter ->
                val sign = if (filter.gainDb >= 0) "+" else ""
                appendLine(
                    "${index + 1}. ${Fmt.fixed(filter.hz, 1)} Hz  ${sign}${Fmt.fixed(filter.gainDb, 1)} dB  Q ${Fmt.fixed(filter.q, 2)}",
                )
            }
        }
    }
}
