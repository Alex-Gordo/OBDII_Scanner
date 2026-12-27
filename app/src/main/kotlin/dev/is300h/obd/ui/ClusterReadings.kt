package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.lfa.ClusterAlert
import dev.is300h.obd.lfa.ClusterReading

/** Live values for the dial. Anything the car did not answer stays null and shows as "—". */
internal fun liveReading(state: ObdUiState, clock: String): ClusterReading {
    val live = state.live
    val hybrid = state.hybrid
    val rpm = live.rpm?.toFloat() ?: 0f
    val speed = live.speedKmh?.toFloat() ?: 0f
    return ClusterReading(
        rpm = rpm,
        speedKmh = speed,
        rpmKnown = live.rpm != null,
        speedKnown = live.speedKmh != null,
        coolantC = live.coolantC?.toFloat(),
        volts = live.controlModuleVoltage?.toFloat() ?: hybrid.auxBatteryV?.toFloat(),
        soc = hybrid.socPercent?.toFloat() ?: live.hybridSocPct?.toFloat(),
        packKw = hybrid.packPowerKw?.toFloat(),
        fuelRate = live.fuelRateLph?.toFloat(),
        evShare = state.tripLive?.evDistancePct?.toFloat(),
        mg1Rpm = hybrid.mg1Rpm?.toFloat(),
        mg2Rpm = hybrid.mg2Rpm?.toFloat(),
        mg2Torque = hybrid.mg2TorqueNm?.toFloat(),
        hvTempC = hybrid.temperaturesC.maxOfOrNull { it.celsius }?.toFloat(),
        blockMin = hybrid.minBlockV?.toFloat(),
        blockMax = hybrid.maxBlockV?.toFloat(),
        blockDelta = hybrid.deltaBlockV?.toFloat(),
        healthScore = state.lastHealth?.score,
        blocks = hybrid.blockVolts.map { it.toFloat() },
        tripKm = state.tripLive?.distanceKm?.toFloat(),
        tripMin = state.tripLive?.let { (it.durationMs / 60_000L).toInt() },
        consumption = state.tripLive?.let { trip ->
            if (trip.distanceKm > 0.2) (trip.fuelLiters / trip.distanceKm * 100.0).toFloat() else null
        },
        odometerKm = null,
        fuelPct = live.fuelLevelPct?.toFloat(),
        outsideC = null,
        inverterC = hybrid.inverterCoolantC?.toFloat(),
        clock = clock,
        // The car is not asked for its gear. Moving reads as drive; at a stop P, N, and D look the same.
        gear = if (speed < 1f) "—" else "D",
        connected = state.connectedName != null,
        demo = false,
        profile = state.profile.displayName,
        audioAdvice = "—",
        rtaDb = emptyList(),
        targetDb = emptyList(),
        alerts = state.alerts.map {
            val severity = when (it.kind) {
                AlertKind.HV_TEMP, AlertKind.NEW_DTC -> "HIGH"
                else -> "WATCH"
            }
            ClusterAlert(severity, it.title, it.message)
        },
        warnBattery = state.alerts.any { it.kind == AlertKind.TWELVE_VOLT } ||
            ((live.controlModuleVoltage ?: hybrid.auxBatteryV)?.let { it < 12.1 } == true),
        warnCheckEngine = state.alerts.any { it.kind == AlertKind.NEW_DTC },
        warnCoolant = (live.coolantC ?: 0) >= 105,
    )
}
