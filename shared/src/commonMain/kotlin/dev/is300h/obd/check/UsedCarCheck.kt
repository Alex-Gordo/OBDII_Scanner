package dev.is300h.obd.check

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfile

data class UsedCarReport(
    val timestampMs: Long,
    val profileId: String,
    val milOn: Boolean?,
    val storedDtcs: List<DtcDecoder.Dtc>,
    val pendingDtcs: List<DtcDecoder.Dtc>,
    val permanentDtcs: List<DtcDecoder.Dtc>,
    val toyotaDtcs: List<DtcDecoder.Dtc>,
    val readiness: ReadinessDecoder.Status?,
    val distanceSinceClearKm: Int?,
    val hybrid: HybridSnapshot,
    val notes: List<String>,
    /** Code lists whose reply was cut short, so codes may be missing. */
    val incompleteDtcs: Set<DtcDecoder.Kind> = emptySet(),
    val demo: Boolean = false,
) {
    /** @param time when the check ran, on the phone's clock */
    fun toText(time: String): String = buildString {
        appendLine("Used-car check")
        if (demo) appendLine("DEMO. Simulated data, not a real car.")
        appendLine("Profile: $profileId")
        appendLine("Time: $time")
        appendLine("MIL: ${milOn?.let { if (it) "ON" else "off" } ?: "no response"}")
        appendLine("Distance since codes cleared: ${distanceSinceClearKm?.let { "$it km" } ?: "no response"}")
        appendLine("Stored DTCs: ${fmt(storedDtcs, DtcDecoder.Kind.STORED)}")
        appendLine("Pending DTCs: ${fmt(pendingDtcs, DtcDecoder.Kind.PENDING)}")
        appendLine("Permanent DTCs: ${fmt(permanentDtcs, DtcDecoder.Kind.PERMANENT)}")
        appendLine("Toyota enhanced DTCs (community, unverified): ${fmt(toyotaDtcs, DtcDecoder.Kind.TOYOTA_ENHANCED)}")
        readiness?.monitors?.forEach { m ->
            if (m.supported) {
                appendLine("Monitor ${m.name}: ${if (m.complete) "complete" else "NOT READY"}")
            }
        }
        appendLine("HV blocks: ${hybrid.blockVolts.size}  min=${hybrid.minBlockV} max=${hybrid.maxBlockV} pairΔ=${hybrid.deltaBlockV} rawΔ=${hybrid.rawDeltaBlockV}")
        appendLine("HV SOC: ${hybrid.socPercent ?: "no response"}  pack ${hybrid.packVoltageV ?: "—"} V  ${hybrid.packCurrentA ?: "—"} A")
        appendLine("MG1 ${hybrid.mg1Rpm ?: "—"} rpm / ${hybrid.mg1TorqueNm ?: "—"} Nm   MG2 ${hybrid.mg2Rpm ?: "—"} rpm / ${hybrid.mg2TorqueNm ?: "—"} Nm")
        appendLine("temps: ${hybrid.temperaturesC.joinToString { "${it.name}=${it.celsius}" }}")
        notes.forEach { appendLine("Note: $it") }
        appendLine("Read-only. Codes were not cleared.")
    }

    private fun fmt(list: List<DtcDecoder.Dtc>, kind: DtcDecoder.Kind): String =
        if (kind in incompleteDtcs) {
            "INCOMPLETE reply, codes may be missing. Received: ${list.joinToString { it.code }.ifEmpty { "none" }}"
        } else if (list.isEmpty()) "none reported (a silent ECU also returns an empty list)" else list.joinToString { it.code }
}

object UsedCarCheck {
    fun build(
        nowMs: Long,
        profile: VehicleProfile,
        readiness: ReadinessDecoder.Status?,
        stored: List<DtcDecoder.Dtc>,
        pending: List<DtcDecoder.Dtc>,
        permanent: List<DtcDecoder.Dtc>,
        toyota: List<DtcDecoder.Dtc>,
        distanceKm: Int?,
        hybrid: HybridSnapshot,
        incompleteDtcs: Set<DtcDecoder.Kind> = emptySet(),
        demo: Boolean = false,
    ): UsedCarReport = UsedCarReport(
        timestampMs = nowMs,
        profileId = profile.id,
        milOn = readiness?.milOn,
        storedDtcs = stored,
        pendingDtcs = pending,
        permanentDtcs = permanent,
        toyotaDtcs = toyota,
        readiness = readiness,
        distanceSinceClearKm = distanceKm,
        hybrid = hybrid,
        notes = buildList {
            add("SAE Mode 01/03/07/0A are standard. Hybrid PIDs are community-sourced.")
            if (profile.hasCentralGateway) {
                add("This profile may sit behind a Central Gateway. Missing items are 'no response', not a pass.")
            }
            if (incompleteDtcs.isNotEmpty()) {
                add("At least one code list is incomplete. Run the check again before relying on it.")
            }
            if (profile.communitySourced) addAll(profile.notes)
        },
        incompleteDtcs = incompleteDtcs,
        demo = demo,
    )
}
