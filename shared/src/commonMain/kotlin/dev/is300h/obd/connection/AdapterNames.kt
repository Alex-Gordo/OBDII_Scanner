package dev.is300h.obd.connection

/**
 * Name heuristics for cheap ELM327 adapters. The Veepeak OBDCheck BLE+ advertises
 * as "VEEPEAK". Other common labels are included so the picker can highlight
 * likely adapters without hiding unknown devices.
 */
object AdapterNames {
    private val HINTS = listOf(
        "VEEPEAK",
        "OBDII",
        "OBD2",
        "OBD-II",
        "OBD",
        "IOS-VLINK",
        "VLINK",
        "V-LINK",
        "VGATE",
        "ELM327",
        "ELM",
        "KONNWEI",
    )

    fun looksLikeObdAdapter(name: String?): Boolean {
        if (name.isNullOrBlank()) return false
        val upper = name.uppercase()
        return HINTS.any { upper.contains(it) }
    }
}
