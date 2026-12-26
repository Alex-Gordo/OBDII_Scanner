package dev.is300h.obd.pid

/**
 * Block voltage-diff helper.
 *
 * Public Dr. Prius owner notes treat ~0.1 V as typical for a healthy Prius-like
 * pair-block pack and ~0.3 V as a watch line under load. Those numbers are
 * community guidance, not a Toyota specification.
 *
 * A 2019+ ES NiMH pack can report mixed ~16 V and ~32 V sense blocks. Raw
 * max−min is then ~16 V and meaningless, so [evaluate] also computes a
 * similar-width pair delta.
 */
object VoltageDiff {
    enum class Band { UNKNOWN, HEALTHY, WATCH, HIGH }

    data class Result(
        val rawDeltaV: Double?,
        val pairDeltaV: Double?,
        val mixedWidths: Boolean,
        val band: Band,
        val guidance: String,
    )

    const val HEALTHY_MAX_V = 0.20
    const val WATCH_MAX_V = 0.30

    fun evaluate(blocks: List<Double>): Result {
        if (blocks.size < 2) {
            return Result(null, null, false, Band.UNKNOWN, GUIDANCE)
        }
        val min = blocks.minOrNull()!!
        val max = blocks.maxOrNull()!!
        val raw = max - min
        val mixed = min > 0.0 && max / min >= 1.4 && raw > 1.0
        val pair = if (mixed) similarWidthDelta(blocks) ?: raw else raw
        return Result(raw, pair, mixed, bandFor(pair), GUIDANCE)
    }

    fun bandFor(deltaV: Double?): Band = when {
        deltaV == null -> Band.UNKNOWN
        deltaV < HEALTHY_MAX_V -> Band.HEALTHY
        deltaV <= WATCH_MAX_V -> Band.WATCH
        else -> Band.HIGH
    }

    fun label(band: Band): String = when (band) {
        Band.UNKNOWN -> "no response"
        Band.HEALTHY -> "typical"
        Band.WATCH -> "watch"
        Band.HIGH -> "high"
    }

    private fun similarWidthDelta(blocks: List<Double>): Double? {
        val groups = blocks.groupBy { (it / 4.0).toInt() }.values.filter { it.size >= 2 }
        if (groups.isEmpty()) return null
        return groups.maxOf { group -> group.maxOrNull()!! - group.minOrNull()!! }
    }

    const val GUIDANCE =
        "Community guidance: healthy pair-block packs often sit near 0.1 V; brief peaks toward 0.3 V are commonly treated as still acceptable. Not a dealer diagnosis."
}
