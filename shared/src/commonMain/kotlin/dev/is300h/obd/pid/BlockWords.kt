package dev.is300h.obd.pid

import dev.is300h.obd.vehicle.BlockDecodeStyle

/** The aux 12 V word starts at -40 V, so read as a block even 0 V is above every real block. */
private const val AUX_WORD_MIN_V = 40.0

/**
 * The part of a 2181 reply that holds block voltages, one entry for each word.
 *
 * A dead block or a broken sense wire reads far too low, and its neighbour can read too high.
 * Such a block must stay in the list: ending there would hide it and every block after it.
 */
internal fun blockWords(words: List<Double>, style: BlockDecodeStyle): List<Double> {
    val normal = style.minV..style.maxV
    val aux = words.indexOfFirst { it > AUX_WORD_MIN_V }
    val tooHigh = words.indexOfFirst { it > style.maxV }
    val end = when {
        aux >= 0 -> aux
        tooHigh >= 0 -> tooHigh
        else -> maxOf(words.takeWhile { it in normal }.size, minOf(words.size, style.minCount))
    }
    // Without one normal block this is a control unit that is not ready, not a pack of dead blocks.
    return words.take(end).takeIf { list -> list.any { it in normal } }.orEmpty()
}

/** Packs with fewer blocks may leave the last slots at zero. */
internal fun withoutEmptySlots(slots: List<Double>, style: BlockDecodeStyle): List<Double> {
    val used = slots.indexOfLast { it > 0.0 } + 1
    return slots.take(maxOf(used, minOf(slots.size, style.minCount)))
}

/**
 * For replies without an end marker. A low value between normal ones is a dead cell or block.
 * After the last normal one it is taken for padding, because the real count is not known.
 */
internal fun keepDead(words: List<Double>, normal: ClosedFloatingPointRange<Double>): List<Double> =
    words.take(words.indexOfLast { it in normal } + 1).filter { it <= normal.endInclusive }
