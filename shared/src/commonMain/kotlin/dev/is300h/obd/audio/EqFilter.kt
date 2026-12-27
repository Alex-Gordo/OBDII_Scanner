package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.max

data class EqFilter(
    val hz: Double,
    val gainDb: Double,
    val q: Double,
)

/** Wider filters for a wider peak or dip around [index]. */
internal fun qFor(error: DoubleArray, index: Int, cut: Boolean): Double {
    val center = error[index]
    var width = 1
    var left = index - 1
    while (left >= 0 && sameSide(error[left], center, cut) && abs(error[left]) >= abs(center) * 0.5) {
        width++
        left--
    }
    var right = index + 1
    while (right <= error.lastIndex && sameSide(error[right], center, cut) && abs(error[right]) >= abs(center) * 0.5) {
        width++
        right++
    }
    return when {
        width >= 4 -> 0.7
        width >= 2 -> 1.0
        else -> if (cut) 1.4 else 1.0
    }.let { max(it, 0.5) }
}

private fun sameSide(value: Double, center: Double, cut: Boolean): Boolean =
    if (cut) value > 0.0 && center > 0.0 else value < 0.0 && center < 0.0
