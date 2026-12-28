package dev.is300h.obd.alerts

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
    
    /** By kind and urgency, so a problem that becomes urgent does not wait. */
    private val lastFired = mutableMapOf<Pair<AlertKind, Boolean>, Long>()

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
                        urgent = DtcGuide.isUrgent(code),
                    )
                }
            }
            lastDtcs = current
        }
        for (event in AlertRules.current(nowMs, live, hybrid, settings)) {
            val key = event.kind to event.urgent
            val last = lastFired[key]
            if (last != null && nowMs - last < cooldownMs) continue
            events += event
            lastFired[key] = nowMs
        }
        return events
    }

    fun seedDtcs(codes: Collection<String>) {
        lastDtcs = codes.toSet()
    }
}
