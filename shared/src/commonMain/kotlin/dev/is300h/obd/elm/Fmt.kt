package dev.is300h.obd.elm

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.round

/** Portable formatting helpers. [String.format] is not available on every KMP target. */
object Fmt {
    fun hexByte(value: Int): String =
        (value and 0xFF).toString(16).uppercase().padStart(2, '0')

    fun hex(value: Int, width: Int): String =
        value.toString(16).uppercase().padStart(width, '0')

    fun fixed(value: Double, decimals: Int): String {
        val factor = 10.0.pow(decimals)
        val rounded = round(value * factor) / factor
        val negative = rounded < 0
        val absVal = abs(rounded)
        val whole = absVal.toLong()
        if (decimals <= 0) return (if (negative) "-" else "") + whole.toString()
        val frac = round((absVal - whole) * factor).toInt().coerceAtMost(factor.toInt() - 1)
        return (if (negative) "-" else "") + whole.toString() + "." + frac.toString().padStart(decimals, '0')
    }
}
