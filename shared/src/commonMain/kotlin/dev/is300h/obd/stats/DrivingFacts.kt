package dev.is300h.obd.stats

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.trip.TripSummary

/** Short sentences about someone's driving. A sentence without enough data behind it is left out. */
object DrivingFacts {
    private const val MIN_JOURNEYS = 5

    /** [hourOf] and [dayOf] turn a time into the hour (0 to 23) and the day name on the phone's clock. */
    fun of(stats: DrivingStats, trips: List<TripSummary>, hourOf: (Long) -> Int, dayOf: (Long) -> String): List<String> = buildList {
        if (stats.journeys == 0) return@buildList
        if (stats.engineOffKm >= 1) {
            add("The engine was off for ${whole(stats.engineOffPct)}% of the distance. That is ${whole(stats.engineOffKm)} km.")
        }
        standing(stats)?.let(::add)
        val journeys = Journey.join(trips)
        if (journeys.size < MIN_JOURNEYS) return@buildList
        add("An average trip is ${Fmt.fixed(journeys.sumOf { it.distanceKm } / journeys.size, 1)} km long.")
        val short = journeys.count { it.distanceKm < 5 }
        if (short > 0) add("$short of your ${journeys.size} trips ${if (short == 1) "was" else "were"} shorter than 5 km.")
        val (hour, starts) = journeys.groupingBy { hourOf(it.startedMs) }.eachCount().maxBy { it.value }
        if (starts > 1) add("You start most often between ${clock(hour)} and ${clock((hour + 1) % 24)}: $starts trips.")
        val (day, km) = journeys.groupBy { dayOf(it.startedMs) }.mapValues { (_, list) -> list.sumOf { it.distanceKm } }.maxBy { it.value }
        add("$day is the day you drive the most: ${whole(km)} km in all.")
    }

    private fun standing(stats: DrivingStats): String? {
        val moving = stats.movingMs ?: return null
        val standing = stats.standingMs ?: return null
        val minutes = standing / 60_000
        if (minutes < 1) return null
        return "You stood still for ${whole(standing * 100.0 / (moving + standing))}% of the time: ${duration(standing)}."
    }

    /** "3 h 05 min" or "12 min". */
    fun duration(ms: Long): String {
        val minutes = ms / 60_000
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${(minutes % 60).toString().padStart(2, '0')} min"
    }

    private fun clock(hour: Int) = "${hour.toString().padStart(2, '0')}:00"

    private fun whole(v: Double) = Fmt.fixed(v, 0)
}
