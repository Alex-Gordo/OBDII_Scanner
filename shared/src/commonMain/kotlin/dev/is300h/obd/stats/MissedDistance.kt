package dev.is300h.obd.stats

import dev.is300h.obd.trip.TripSummary

/**
 * Km driven while the app was not connected, from the car's own counter: what it shows at the
 * start of a trip minus what it showed at the end of the one before.
 */
internal object MissedDistance {
    /** Nobody averages more, so a bigger jump means another car or another counter. */
    private const val MAX_AVERAGE_KMH = 130.0

    /** Missed km before each trip of [all], keyed by the trip's id. A trip is left out when nothing can be said. */
    fun beforeEachTrip(all: List<TripSummary>): Map<String, Int> =
        all.groupBy { it.profileId }.values.flatMap { car ->
            car.sortedBy { it.startedMs }.zipWithNext { before, after -> gap(before, after)?.let { after.id to it } }
        }.filterNotNull().toMap()

    private fun gap(before: TripSummary, after: TripSummary): Int? {
        val from = before.driving?.counterEndKm ?: return null
        val to = after.driving?.counterStartKm ?: return null
        val hours = (after.startedMs - before.endedMs).coerceAtLeast(0) / 3_600_000.0
        // A lower number means that the codes were cleared. The counter itself moves in whole km.
        return (to - from).takeIf { it >= 0 && it <= hours * MAX_AVERAGE_KMH + 1 }
    }
}
