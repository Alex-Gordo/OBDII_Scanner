package dev.is300h.obd.alerts

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.pid.Mode01Decoder

/** User-configurable alert thresholds. Defaults are conservative starter values. */
data class AlertSettings(
    val hvTempC: Double = 45.0,
    val twelveVoltLow: Double = 12.0,
    val blockDeltaV: Double = 0.30,
    val notifyNewDtcs: Boolean = true,
)

enum class AlertKind { NEW_DTC, HV_TEMP, TWELVE_VOLT, BLOCK_DELTA }

data class AlertEvent(
    val kind: AlertKind,
    val title: String,
    val message: String,
    val timestampMs: Long,
)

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
                    )
                }
            }
            lastDtcs = current
        }
        val maxTemp = hybrid.temperaturesC.maxOfOrNull { it.celsius }
        if (maxTemp != null && maxTemp >= settings.hvTempC) {
            maybeAdd(events, AlertKind.HV_TEMP, nowMs, cooldownMs) {
                AlertEvent(
                    AlertKind.HV_TEMP,
                    "HV battery temperature high",
                    "Pack probe ${Fmt.fixed(maxTemp, 1)} °C (threshold ${settings.hvTempC} °C).",
                    nowMs,
                )
            }
        }
        val twelve = live.controlModuleVoltage ?: hybrid.auxBatteryV
        if (twelve != null && twelve < settings.twelveVoltLow) {
            maybeAdd(events, AlertKind.TWELVE_VOLT, nowMs, cooldownMs) {
                AlertEvent(
                    AlertKind.TWELVE_VOLT,
                    "12 V system low",
                    "Reading ${Fmt.fixed(twelve, 2)} V (threshold ${settings.twelveVoltLow} V).",
                    nowMs,
                )
            }
        }
        val delta = hybrid.deltaBlockV ?: hybrid.rawDeltaBlockV
        if (delta != null && delta >= settings.blockDeltaV) {
            maybeAdd(events, AlertKind.BLOCK_DELTA, nowMs, cooldownMs) {
                AlertEvent(
                    AlertKind.BLOCK_DELTA,
                    "HV block delta high",
                    "Delta ${Fmt.fixed(delta, 3)} V (threshold ${settings.blockDeltaV} V). Community PID, verify on the car.",
                    nowMs,
                )
            }
        }
        return events
    }

    fun seedDtcs(codes: Collection<String>) {
        lastDtcs = codes.toSet()
    }

    private fun maybeAdd(
        events: MutableList<AlertEvent>,
        kind: AlertKind,
        nowMs: Long,
        cooldownMs: Long,
        build: () -> AlertEvent,
    ) {
        val last = lastFired[kind]
        if (last == null || nowMs - last >= cooldownMs) {
            events += build()
            lastFired[kind] = nowMs
        }
    }
}
