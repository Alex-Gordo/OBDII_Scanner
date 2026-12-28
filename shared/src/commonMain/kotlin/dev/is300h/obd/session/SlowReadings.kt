package dev.is300h.obd.session

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.vehicle.HybridDecoderKind.*

/** Hybrid readings that change over minutes. Asking for them every time only delays the live ones. */
internal object SlowReadings {
    /** Temperatures, coolant, block resistance and the fan. No other query fills in the same values. */
    val DECODERS = setOf(
        MODE21_2187_TEMPS, MODE22_1814_TEMPS,
        MODE21_2170_INV1, MODE21_2171_INV2, MODE21_2175_INV_COOLANT,
        MODE22_10A4_INV1, MODE22_10A5_INV2, MODE22_10B2_COOLANT,
        MODE21_2195_IR, MODE21_219B_FAN,
    )

    /** Inverter temperatures. An overheating inverter must raise an alert on every screen. */
    val WATCHED = setOf(MODE21_2170_INV1, MODE21_2171_INV2, MODE22_10A4_INV1, MODE22_10A5_INV2)

    /**
     * Fills the values of the [skipped] queries in from [previous]. When the car answered
     * none of the others, it may be gone, so the old values are dropped too.
     */
    fun keep(fresh: HybridSnapshot, previous: HybridSnapshot, skipped: List<String>, order: List<String>): HybridSnapshot {
        if (fresh.pidStatus.values.none { it.startsWith("ok") }) return fresh
        val status = fresh.pidStatus + previous.pidStatus.filterKeys { it in skipped }
        return fresh.copy(
            temperaturesC = previous.temperaturesC,
            inverterMg1TempC = previous.inverterMg1TempC,
            inverterMg2TempC = previous.inverterMg2TempC,
            inverterCoolantC = previous.inverterCoolantC,
            blockResistancesOhm = previous.blockResistancesOhm,
            coolingFanMode = previous.coolingFanMode,
            // The status list keeps the order of the profile.
            pidStatus = (order.filter { it in status } + status.keys).distinct().associateWith { status.getValue(it) },
            raw = fresh.raw + previous.raw.filterKeys { it in skipped },
        )
    }
}
