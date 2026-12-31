package dev.is300h.obd.trip

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder

/** Adds up one trip from the samples of each poll cycle. */
class TripTracker(
    val id: String,
    val profileId: String,
    val startedMs: Long,
) {
    private var lastMs: Long = startedMs
    private var distanceKm = 0.0
    private var evTimeMs = 0L
    private var evDistanceKm = 0.0
    private var movingTimeMs = 0L
    private val fuel = FuelMeter()
    private val driving = DrivingMeter()
    private val regen = RegenMeter(startedMs)
    private var socStart: Double? = null
    private var socEnd: Double? = null

    fun add(sample: TripSample) {
        val sinceLastMs = (sample.timestampMs - lastMs).coerceAtLeast(0)
        // Android can pause the app. What the car did meanwhile is not known, and this sample says nothing about it.
        val paused = sinceLastMs > MAX_GAP_MS
        val dtMs = if (paused) 0 else sinceLastMs
        if (paused) regen.skipTo(sample.timestampMs)
        lastMs = sample.timestampMs
        val hours = dtMs / 3_600_000.0
        val speed = sample.speedKmh ?: 0
        val engineOff = sample.rpm != null && sample.rpm < ENGINE_OFF_RPM
        if (speed > 0) {
            val dKm = speed * hours
            distanceKm += dKm
            movingTimeMs += dtMs
            if (engineOff) {
                evTimeMs += dtMs
                evDistanceKm += dKm
            }
        }
        fuel.add(sample, hours)
        driving.add(sample, dtMs)
        regen.add(sample, coasting = speed > 0 && engineOff)
        if (sample.socPercent != null) {
            if (socStart == null) socStart = sample.socPercent
            socEnd = sample.socPercent
        }
    }

    fun snapshot(endedMs: Long, pricePerLiterIls: Double?): TripSummary = TripSummary(
        id = id,
        profileId = profileId,
        startedMs = startedMs,
        endedMs = endedMs,
        durationMs = (endedMs - startedMs).coerceAtLeast(0),
        distanceKm = distanceKm,
        evTimeMs = evTimeMs,
        evDistanceKm = evDistanceKm,
        evTimePct = if (movingTimeMs > 0) evTimeMs * 100.0 / movingTimeMs else 0.0,
        evDistancePct = if (distanceKm > 0) evDistanceKm * 100.0 / distanceKm else 0.0,
        regenWh = regen.wattHours,
        regenNote = if (regen.wattHours != null) {
            "Regen Wh ≈ ∫ |I|·V dt while moving, engine off, and pack current < 0. Community PIDs, unverified."
        } else {
            "Regen not estimated (pack current/voltage unavailable)."
        },
        fuelLiters = fuel.liters,
        fuelSource = fuel.source,
        fuelCostIls = pricePerLiterIls?.takeIf { fuel.source != FuelMeter.NO_SOURCE }?.let { fuel.liters * it },
        socStart = socStart,
        socEnd = socEnd,
        driving = driving.snapshot(),
    )

    companion object {
        private const val ENGINE_OFF_RPM = 50.0

        /** Longer than any round of readings, also with a slow adapter. */
        private const val MAX_GAP_MS = 60_000L

        fun sampleFrom(
            nowMs: Long,
            live: Mode01Decoder.LiveSample,
            hybrid: HybridSnapshot,
            packIsNew: Boolean = true,
            speedAtMs: Long = nowMs,
        ): TripSample = TripSample(
            timestampMs = nowMs,
            rpm = live.rpm,
            speedKmh = live.speedKmh,
            fuelRateLph = live.fuelRateLph,
            mafGps = live.mafGps,
            packCurrentA = hybrid.packCurrentA,
            packVoltageV = hybrid.packVoltageV,
            socPercent = hybrid.socPercent ?: live.hybridSocPct,
            packIsNew = packIsNew,
            speedAtMs = speedAtMs,
            counterKm = live.distanceSinceClearKm,
        )
    }
}
