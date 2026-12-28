package dev.is300h.obd.stats

import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.trip.TripSummary

/** Totals and records over a set of saved trips. Null means that no trip had the reading. */
data class DrivingStats(
    val journeys: Int,
    val distanceKm: Double,
    val movingMs: Long?,
    val standingMs: Long?,
    val fuelLiters: Double?,
    val fuelCostIls: Double?,
    /** The part of [distanceKm] for which the car reported fuel. */
    val fuelKnownKm: Double,
    val consumption: Double?,
    val engineOffKm: Double,
    val recoveredWh: Double?,
    /** Km that only the car's own counter saw. */
    val missedKm: Int?,
    val longest: Journey?,
    val thriftiest: Journey?,
    val topSpeed: Record?,
    val hardestAccel: Record?,
    val hardestBrake: Record?,
) {
    /** A best value and the trip it comes from. */
    data class Record(val value: Double, val atMs: Long)

    val engineOffPct: Double get() = if (distanceKm > 0) engineOffKm * 100.0 / distanceKm else 0.0

    companion object {
        /** A shorter drive is mostly a cold or a warm start. */
        private const val MIN_THRIFTY_KM = 5.0

        /**
         * Statistics of [trips]. [history] holds every saved trip, because the km missed before
         * the first of [trips] are counted from the trip before it.
         */
        fun of(trips: List<TripSummary>, history: List<TripSummary>, pricePerLiterIls: Double): DrivingStats {
            val journeys = Journey.join(trips)
            val driving = trips.mapNotNull { it.driving }
            val fuelled = trips.filter { it.fuelKnown }
            val missed = MissedDistance.beforeEachTrip(history).let { gaps -> trips.mapNotNull { gaps[it.id] } }
            return DrivingStats(
                journeys = journeys.size,
                distanceKm = trips.sumOf { it.distanceKm },
                movingMs = driving.takeIf { it.isNotEmpty() }?.sumOf { it.movingMs },
                standingMs = driving.takeIf { it.isNotEmpty() }?.sumOf { it.standingMs },
                fuelLiters = fuelled.takeIf { it.isNotEmpty() }?.sumOf { it.fuelLiters },
                fuelCostIls = fuelled.mapNotNull { FuelCost.cost(it, pricePerLiterIls) }.takeIf { it.isNotEmpty() }?.sum(),
                fuelKnownKm = fuelled.sumOf { it.distanceKm },
                consumption = consumptionOf(trips),
                engineOffKm = trips.sumOf { it.engineOffKm },
                recoveredWh = trips.mapNotNull { it.regenWh }.takeIf { it.isNotEmpty() }?.sum(),
                missedKm = missed.takeIf { it.isNotEmpty() }?.sum(),
                longest = journeys.maxByOrNull { it.distanceKm },
                thriftiest = journeys.filter { it.distanceKm >= MIN_THRIFTY_KM && it.consumption != null }.minByOrNull { it.consumption!! },
                topSpeed = record(trips) { d -> d.topSpeedKmh.takeIf { it > 0 }?.toDouble() },
                hardestAccel = record(trips) { it.hardestAccel },
                hardestBrake = record(trips) { it.hardestBrake },
            )
        }

        private fun record(trips: List<TripSummary>, value: (dev.is300h.obd.trip.TripDriving) -> Double?): Record? =
            trips.mapNotNull { t -> t.driving?.let(value)?.let { Record(it, t.startedMs) } }.maxByOrNull { it.value }
    }
}
