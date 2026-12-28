package dev.is300h.obd.trip

/**
 * Per-trip EV-mode and fuel accounting.
 *
 * EV mode: RPM ≈ 0 while speed > 0. Regen estimate integrates negative pack
 * current × pack voltage while moving with the engine off. With the engine on,
 * the generator charges the pack too, and that energy came from fuel. Both are unverified
 * on the owner's cars.
 */
data class TripSample(
    val timestampMs: Long,
    val rpm: Double?,
    val speedKmh: Int?,
    val fuelRateLph: Double?,
    val mafGps: Double?,
    val packCurrentA: Double?,
    val packVoltageV: Double?,
    val socPercent: Double?,
    /** False when the pack values are repeated from an earlier sample. */
    val packIsNew: Boolean = true,
    /** When the speed was read. The rest of a round of readings can take seconds more. */
    val speedAtMs: Long = timestampMs,
    /** The car's own distance counter, km since codes were cleared. */
    val counterKm: Int? = null,
)

data class TripSummary(
    val id: String,
    val profileId: String,
    val startedMs: Long,
    val endedMs: Long,
    val durationMs: Long,
    val distanceKm: Double,
    val evTimeMs: Long,
    val evDistanceKm: Double,
    val evTimePct: Double,
    val evDistancePct: Double,
    val regenWh: Double?,
    val regenNote: String,
    val fuelLiters: Double,
    val fuelSource: String,
    val fuelCostIls: Double?,
    val socStart: Double?,
    val socEnd: Double?,
    val driving: TripDriving? = null,
) {
    /** Without a fuel reading [fuelLiters] is 0, which must not be shown as "no fuel used". */
    val fuelKnown: Boolean get() = fuelSource != FuelMeter.NO_SOURCE

    /** Distance with the engine off. A saved trip keeps only the share. */
    val engineOffKm: Double get() = distanceKm * evDistancePct / 100.0
}
