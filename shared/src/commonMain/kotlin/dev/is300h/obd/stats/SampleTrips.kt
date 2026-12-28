package dev.is300h.obd.stats

import dev.is300h.obd.trip.TripDriving
import dev.is300h.obd.trip.TripSummary

/** Made-up trips, to show what the statistics look like before the first real drive. Never saved. */
object SampleTrips {
    private const val HOUR_MS = 3_600_000L
    private const val DAY_MS = 24 * HOUR_MS

    /** A commute and longer weekend drives over the last eight weeks before [nowMs]. */
    fun before(nowMs: Long, profileId: String): List<TripSummary> {
        var counterKm = 4_200
        return (56 downTo 1).flatMap { daysAgo ->
            val km = when (daysAgo % 7) {
                0 -> listOf(64.0 + daysAgo % 5 * 9)
                6 -> emptyList()
                else -> listOf(17.5 + daysAgo % 3, 18.0 + daysAgo % 4)
            }
            km.mapIndexed { index, distance ->
                val startKm = counterKm
                counterKm += distance.toInt()
                val trip = trip(nowMs - daysAgo * DAY_MS + index * 9 * HOUR_MS, distance, daysAgo + index, profileId, startKm, counterKm)
                // Now and then the app was not connected.
                if (daysAgo % 11 == 0) counterKm += 12
                trip
            }
        }.filter { it.endedMs <= nowMs }
    }

    private fun trip(startedMs: Long, km: Double, seed: Int, profileId: String, startKm: Int, endKm: Int): TripSummary {
        val movingMs = (km / (if (km > 40) 78 else 34) * HOUR_MS).toLong()
        val standingMs = movingMs / (4 + seed % 4)
        val offPct = if (km > 40) 24.0 + seed % 6 else 46.0 + seed % 13
        val liters = km * (4.6 + seed % 7 * 0.2) / 100.0
        return TripSummary(
            id = "sample_$startedMs",
            profileId = profileId,
            startedMs = startedMs,
            endedMs = startedMs + movingMs + standingMs,
            durationMs = movingMs + standingMs,
            distanceKm = km,
            evTimeMs = 0,
            evDistanceKm = 0.0,
            evTimePct = offPct,
            evDistancePct = offPct,
            regenWh = km * 45,
            regenNote = "",
            fuelLiters = liters,
            fuelSource = "sample",
            fuelCostIls = null,
            socStart = null,
            socEnd = null,
            driving = TripDriving(movingMs, standingMs, (if (km > 40) 104 else 72) + seed % 8, 7.0 + seed % 5 * 0.6, 9.0 + seed % 6 * 0.7, startKm, endKm),
        )
    }
}
