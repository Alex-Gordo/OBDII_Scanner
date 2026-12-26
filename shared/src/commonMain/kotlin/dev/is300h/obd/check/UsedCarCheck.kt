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
) {
    fun toText(): String = buildString {
        appendLine("Used-car check")
        appendLine("Profile: $profileId")
        appendLine("Time (epoch ms): $timestampMs")
        appendLine("MIL: ${milOn?.let { if (it) "ON" else "off" } ?: "no response"}")
        appendLine("Distance since codes cleared: ${distanceSinceClearKm?.let { "$it km" } ?: "no response"}")
        appendLine("Stored DTCs: ${fmt(storedDtcs)}")
        appendLine("Pending DTCs: ${fmt(pendingDtcs)}")
        appendLine("Permanent DTCs: ${fmt(permanentDtcs)}")
        appendLine("Toyota enhanced DTCs (community, unverified): ${fmt(toyotaDtcs)}")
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

    private fun fmt(list: List<DtcDecoder.Dtc>): String =
        if (list.isEmpty()) "none reported (a silent ECU also returns an empty list)" else list.joinToString { it.code }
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
            if (profile.communitySourced) addAll(profile.notes)
        },
    )
}
