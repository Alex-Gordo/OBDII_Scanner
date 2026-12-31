package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertGuide
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.trip.TripSummary

/** Too short to split into a share with the engine on and one with it off. */
internal val TripSummary.tooShortForShare: Boolean get() = distanceKm < 0.05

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
        evShare = state.tripLive?.takeUnless { it.tooShortForShare }?.evDistancePct?.toFloat(),
        mg1Rpm = hybrid.mg1Rpm?.toFloat(),
        mg2Rpm = hybrid.mg2Rpm?.toFloat(),
        mg2Torque = hybrid.mg2TorqueNm?.toFloat(),
        hvTempC = hybrid.temperaturesC.maxOfOrNull { it.celsius }?.toFloat(),
        blockMin = hybrid.minBlockV?.toFloat(),
        blockMax = hybrid.maxBlockV?.toFloat(),
        blockDelta = hybrid.deltaBlockV?.toFloat(),
        health = liveHealth(state),
        blocks = hybrid.blockVolts.map { it.toFloat() },
        tripKm = state.tripLive?.distanceKm?.toFloat(),
        tripMin = state.tripLive?.let { (it.durationMs / 60_000L).toInt() },
        consumption = state.tripLive?.let { trip ->
            if (trip.fuelKnown && trip.distanceKm > 0.2) (trip.fuelLiters / trip.distanceKm * 100.0).toFloat() else null
        },
        avgKmh = state.tripLive?.let { trip ->
            if (trip.distanceKm > 0.2 && trip.durationMs > 0) (trip.distanceKm / trip.durationMs * 3_600_000.0).toFloat() else null
        },
        fuelNow = FuelCost.litersPer100Km(live.fuelRateLph, live.mafGps, live.speedKmh)?.toFloat(),
        tripCost = state.tripLive?.takeIf { it.fuelKnown }?.fuelCostIls?.toFloat(),
        evKm = state.tripLive?.engineOffKm?.toFloat(),
        odometerKm = null,
        fuelPct = live.fuelLevelPct?.toFloat(),
        inverterC = hybrid.inverterCoolantC?.toFloat(),
        clock = clock,
        // The car is not asked for its gear. Moving reads as drive; at a stop P, N, and D look the same.
        gear = if (speed < 1f) "—" else "D",
        connected = state.connectedName != null,
        carOff = state.carOff,
        replay = state.replay,
        demo = false,
        profile = state.profile.displayName,
        audio = liveAudio(state),
        alerts = liveAlerts(state),
        urgent = liveUrgent(state),
        blindSpots = AlertRules.blindSpots(live, hybrid),
        warnBattery = state.alerts.any { it.kind == AlertKind.TWELVE_VOLT } ||
            ((live.controlModuleVoltage ?: hybrid.auxBatteryV)?.let { it < AlertGuide.TWELVE_VOLT_LAMP } == true),
        warnCheckEngine = state.checks.lightOn ?: state.alerts.any { it.kind == AlertKind.NEW_DTC },
        warnCoolant = (live.coolantC ?: 0) >= AlertGuide.COOLANT_HOT_C,
    )
}
