package dev.is300h.obd.alerts

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/**
 * Pure alert evaluation. Android turns [AlertEvent]s into local notifications.
 * DTC comparison is against the last seen set; codes are never cleared.
 */
class AlertEngine(
    private val settings: AlertSettings = AlertSettings(),
) {
    private var lastDtcs: Set<String> = emptySet()
    private val lastFired = mutableMapOf<AlertKind, Long>()

    fun evaluate(
        nowMs: Long,
        live: Mode01Decoder.LiveSample,
        hybrid: HybridSnapshot,
        dtcs: List<DtcDecoder.Dtc>,
        cooldownMs: Long = 60_000,
    ): List<AlertEvent> {
        val events = mutableListOf<AlertEvent>()
        if (settings.notifyNewDtcs) {
            val current = dtcs.map { it.code }.toSet()
            val fresh = current - lastDtcs
            if (lastDtcs.isNotEmpty() || current.isNotEmpty()) {
                fresh.forEach { code ->
                    events += AlertEvent(
                        AlertKind.NEW_DTC,
                        "New DTC $code",
                        "A diagnostic code appeared. This app does not clear codes.",
                        nowMs,
                        code,
                    )
                }
            }
            lastDtcs = current
        }
        /** Add an alert, unless the same kind fired less than [cooldownMs] ago. */
        fun warn(kind: AlertKind, title: String, message: String) {
            val last = lastFired[kind]
            if (last != null && nowMs - last < cooldownMs) return
            events += AlertEvent(kind, title, message, nowMs)
            lastFired[kind] = nowMs
        }
        val coolant = live.coolantC
        if (coolant != null && coolant >= AlertGuide.COOLANT_HOT_C) {
            warn(AlertKind.COOLANT, "Engine coolant hot", "Reading $coolant °C (warns from ${AlertGuide.COOLANT_HOT_C} °C).")
        }
        val maxTemp = hybrid.temperaturesC.maxOfOrNull { it.celsius }
        if (maxTemp != null && maxTemp >= settings.hvTempC) {
            val reading = "Pack probe ${Fmt.fixed(maxTemp, 1)} °C (threshold ${settings.hvTempC} °C)."
            warn(AlertKind.HV_TEMP, "HV battery temperature high", reading)
        }
        val twelve = live.controlModuleVoltage ?: hybrid.auxBatteryV
        if (twelve != null && twelve < settings.twelveVoltLow) {
            val reading = "Reading ${Fmt.fixed(twelve, 2)} V (threshold ${settings.twelveVoltLow} V)."
            warn(AlertKind.TWELVE_VOLT, "12 V system low", reading)
        }
        val delta = hybrid.deltaBlockV ?: hybrid.rawDeltaBlockV
        if (delta != null && delta >= settings.blockDeltaV) {
            val reading = "Delta ${Fmt.fixed(delta, 3)} V (threshold ${settings.blockDeltaV} V). Community PID, verify on the car."
            warn(AlertKind.BLOCK_DELTA, "HV block delta high", reading)
        }
        return events
    }

    fun seedDtcs(codes: Collection<String>) {
        lastDtcs = codes.toSet()
    }
}
