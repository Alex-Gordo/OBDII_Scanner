package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt
import kotlin.math.ln

/**
 * DSP-mode proposal for an aftermarket processor.
 * Cuts are placed first. A boost is added only for a remaining hole deeper
 * than 3 dB, and boosts stay smaller than cuts. At most [maxFilters] bands.
 * The factory Lexus head unit cannot load these filters.
 */
object ParametricEq {
    const val MAX_FILTERS = 10
    private const val CUT_THRESHOLD_DB = 1.5
    private const val BOOST_THRESHOLD_DB = 3.0
    private const val MAX_CUT_DB = 6.0
    private const val MAX_BOOST_DB = 3.0

    fun propose(
        measured: List<RtaBand>,
        target: List<RtaBand>,
        maxFilters: Int = MAX_FILTERS,
    ): List<EqFilter> {
        val centers = measured.map { it.centerHz }
        if (centers.isEmpty()) return emptyList()
        val error = DoubleArray(centers.size) { index ->
            val want = target.firstOrNull { it.centerHz == centers[index] }?.db ?: 0.0
            measured[index].db - want
        }
        val filters = mutableListOf<EqFilter>()
        val limit = maxFilters.coerceIn(0, MAX_FILTERS)

        while (filters.size < limit) {
            val index = error.indices.maxBy { error[it] }
            if (error[index] < CUT_THRESHOLD_DB) break
            val filter = EqFilter(
                hz = centers[index],
                gainDb = -error[index].coerceAtMost(MAX_CUT_DB),
                q = qFor(error, index, cut = true),
            )
            filters += filter
            applyBell(error, centers, filter)
        }

        while (filters.size < limit) {
            val index = error.indices.minBy { error[it] }
            if (error[index] > -BOOST_THRESHOLD_DB) break
            val filter = EqFilter(
                hz = centers[index],
                gainDb = (-error[index]).coerceAtMost(MAX_BOOST_DB),
                q = qFor(error, index, cut = false),
            )
            filters += filter
            applyBell(error, centers, filter)
        }
        return filters.sortedBy { it.hz }
    }

    fun exportText(filters: List<EqFilter>): String = buildString {
        appendLine("Parametric EQ proposal (external DSP only)")
        appendLine("Cuts preferred. Factory Lexus head unit cannot load these filters.")
        appendLine("freq_hz gain_db q")
        if (filters.isEmpty()) {
            appendLine("No filter above the threshold.")
        } else {
            filters.forEach { filter ->
                val sign = if (filter.gainDb >= 0) "+" else ""
                appendLine(
                    "${Fmt.fixed(filter.hz, 1)} ${sign}${Fmt.fixed(filter.gainDb, 1)} ${Fmt.fixed(filter.q, 2)}",
                )
            }
        }
    }

    /** Approximate peaking-filter magnitude in dB at [freqHz]. */
    fun bellDb(freqHz: Double, filter: EqFilter): Double {
        if (freqHz <= 0.0 || filter.hz <= 0.0) return 0.0
        val octaves = ln(freqHz / filter.hz) / ln(2.0)
        val x = octaves * filter.q * 2.0
        return filter.gainDb / (1.0 + x * x)
    }

    private fun applyBell(error: DoubleArray, centers: List<Double>, filter: EqFilter) {
        for (i in error.indices) {
            error[i] += bellDb(centers[i], filter)
        }
    }
}
