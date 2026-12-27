package dev.is300h.obd.pid

/**
 * Block voltage-diff helper.
 *
 * Public Dr. Prius owner notes treat ~0.1 V as typical for a healthy Prius-like
 * pair-block pack and ~0.3 V as a watch line under load. Those numbers are
 * community guidance, not a Toyota specification.
 *
 * A 2019+ ES NiMH pack can report mixed ~16 V and ~32 V sense blocks. Raw
 * max−min is then ~16 V and meaningless, so [evaluate] compares each block with
 * the others of its own width. Only a pack with ~32 V blocks is treated as mixed:
 * in a ~14.4 V pack a block at half voltage is a fault, not a narrow block.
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

    /** Between a full ~16 V block (about 18 V at most) and an empty ~32 V block. */
    private const val WIDE_BLOCK_MIN_V = 24.0

    fun evaluate(blocks: List<Double>): Result {
        if (blocks.size < 2) {
            return Result(null, null, false, Band.UNKNOWN, GUIDANCE)
        }
        val min = blocks.minOrNull()!!
        val max = blocks.maxOrNull()!!
        val raw = max - min
        val wide = blocks.filter { it >= WIDE_BLOCK_MIN_V }
        val narrow = blocks.filter { it < WIDE_BLOCK_MIN_V }
        val mixed = wide.isNotEmpty() && narrow.isNotEmpty()
        val pair = if (mixed) maxOf(spread(wide), spread(narrow)) else raw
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

    private fun spread(group: List<Double>): Double = group.max() - group.min()

    const val GUIDANCE =
        "Community guidance: healthy pair-block packs often sit near 0.1 V; brief peaks toward 0.3 V are commonly treated as still acceptable. Not a dealer diagnosis."
}
