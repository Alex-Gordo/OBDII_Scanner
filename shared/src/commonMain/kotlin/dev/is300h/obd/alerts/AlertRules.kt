package dev.is300h.obd.alerts

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/** Judges one set of readings. The notifications and the dial both use it, so they always agree. */
object AlertRules {
    /** A hybrid battery is meant to work up to about this temperature. Community figure, see PIDS.md. */
    const val HV_URGENT_C = 50.0

    /** Just below 111 °C, where a 2004 Prius logged a fault. Not verified for the Lexus, see PIDS.md. */
    const val INVERTER_HOT_C = 110.0

    /** Everything that is wrong right now, the most dangerous first. */
    fun current(
        nowMs: Long,
        live: Mode01Decoder.LiveSample,
        hybrid: HybridSnapshot,
        settings: AlertSettings,
    ): List<AlertEvent> = buildList {
        val coolant = live.coolantC
        if (coolant != null && coolant >= AlertGuide.COOLANT_HOT_C) {
            val reading = "Reading $coolant °C (warns from ${AlertGuide.COOLANT_HOT_C} °C)."
            add(AlertEvent(AlertKind.COOLANT, "Engine coolant hot", reading, nowMs, urgent = true))
        }
        val inverter = listOfNotNull(hybrid.inverterMg1TempC, hybrid.inverterMg2TempC).maxOrNull()
        if (inverter != null && inverter >= INVERTER_HOT_C) {
            val reading = "Reading ${Fmt.fixed(inverter, 0)} °C (warns from ${Fmt.fixed(INVERTER_HOT_C, 0)} °C)."
            add(AlertEvent(AlertKind.INVERTER, "Hybrid inverter hot", reading, nowMs, urgent = true))
        }
        val battery = hybrid.temperaturesC.maxOfOrNull { it.celsius }
        if (battery != null && battery >= settings.hvTempC) {
            val urgent = battery >= HV_URGENT_C
            val title = if (urgent) "Hybrid battery overheating" else "HV battery temperature high"
            val reading = "Pack probe ${Fmt.fixed(battery, 1)} °C (threshold ${settings.hvTempC} °C)."
            add(AlertEvent(AlertKind.HV_TEMP, title, reading, nowMs, urgent = urgent))
        }
        val twelve = live.controlModuleVoltage ?: hybrid.auxBatteryV
        if (twelve != null && twelve < settings.twelveVoltLow) {
            // On the move the hybrid system should be charging it. Standing, the car may just be in accessory mode.
            val urgent = (live.speedKmh ?: 0) > 0
            val reading = "Reading ${Fmt.fixed(twelve, 2)} V (threshold ${settings.twelveVoltLow} V)."
            add(AlertEvent(AlertKind.TWELVE_VOLT, if (urgent) "12 V battery not charging" else "12 V system low", reading, nowMs, urgent = urgent))
        }
        val delta = hybrid.deltaBlockV ?: hybrid.rawDeltaBlockV
        if (delta != null && delta >= settings.blockDeltaV) {
            val reading = "Delta ${Fmt.fixed(delta, 3)} V (threshold ${settings.blockDeltaV} V). Community PID, verify on the car."
            add(AlertEvent(AlertKind.BLOCK_DELTA, "HV block delta high", reading, nowMs))
        }
    }

    /** Warnings that cannot come, because the car does not answer the reading behind them. */
    fun blindSpots(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot): List<String> = buildList {
        if (0x05 in live.noResponse) add("engine coolant temperature")
        // Without a status no hybrid query has run yet.
        if (hybrid.pidStatus.isNotEmpty()) {
            if (hybrid.temperaturesC.isEmpty()) add("hybrid battery temperature")
            if (hybrid.inverterMg1TempC == null && hybrid.inverterMg2TempC == null) add("inverter temperature")
        }
        if (0x42 in live.noResponse && hybrid.auxBatteryV == null) add("12 V voltage")
    }
}
