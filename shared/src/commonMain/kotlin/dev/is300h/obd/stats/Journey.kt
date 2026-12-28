package dev.is300h.obd.stats

import dev.is300h.obd.trip.TripSummary

/** One drive as a person counts it: a lost connection starts a new saved trip, but not a new drive. */
data class Journey(val parts: List<TripSummary>) {
    val startedMs: Long get() = parts.first().startedMs
    val distanceKm: Double get() = parts.sumOf { it.distanceKm }

    /** L/100 km over the parts where the car reported fuel, or null without any. */
    val consumption: Double? get() = consumptionOf(parts)

    companion object {
        /** Longer than a reconnect takes, shorter than most stops. */
        private const val MAX_BREAK_MS = 5 * 60_000L

        /** Moving the car in its parking place is not a drive. */
        private const val MIN_KM = 0.2

        /** Joins [trips] of the same car that follow each other within five minutes. Oldest first. */
        fun join(trips: List<TripSummary>): List<Journey> = trips.groupBy { it.profileId }.values
            .flatMap(::joinCar)
            .filter { it.distanceKm >= MIN_KM }
            .sortedBy { it.startedMs }

        private fun joinCar(trips: List<TripSummary>): List<Journey> {
            val groups = mutableListOf<MutableList<TripSummary>>()
            for (trip in trips.sortedBy { it.startedMs }) {
                val last = groups.lastOrNull()?.last()
                if (last != null && trip.startedMs - last.endedMs <= MAX_BREAK_MS) groups.last() += trip else groups += mutableListOf(trip)
            }
            return groups.map(::Journey)
        }
    }
}

/** L/100 km of the trips with a fuel reading. */
internal fun consumptionOf(trips: List<TripSummary>): Double? {
    val known = trips.filter { it.fuelKnown }
    val km = known.sumOf { it.distanceKm }
    return if (km > 0) known.sumOf { it.fuelLiters } / km * 100.0 else null
}
