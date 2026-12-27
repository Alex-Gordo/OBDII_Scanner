package dev.is300h.obd.elm

/** Reads a number the way people type it, with a point or a comma before the decimals. */
object NumberInput {
    /** @return null unless [text] is a number above zero, so the caller can refuse to save it. */
    fun positive(text: String): Double? {
        val number = text.trim().replace(',', '.')
        // toDouble also accepts forms such as "1e3", "NaN" and "2f".
        if (number.any { it !in '0'..'9' && it != '.' }) return null
        return number.toDoubleOrNull()?.takeIf { it > 0.0 }
    }
}
