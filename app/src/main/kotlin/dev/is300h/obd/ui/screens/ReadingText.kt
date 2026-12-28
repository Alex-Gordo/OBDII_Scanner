package dev.is300h.obd.ui.screens



/** A voltage, or a dash without a reading. */
internal fun fmt(v: Double?): String = v?.let { "%.3f V".format(it) } ?: "—"

/** A number with [decimals] digits after the point, or a dash without a reading. */
internal fun num(v: Double?, decimals: Int): String =
    v?.let { "%.${decimals}f".format(it) } ?: "—"
