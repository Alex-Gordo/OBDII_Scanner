package dev.is300h.obd.ui

import dev.is300h.obd.trip.TripSummary
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

/** The time that the statistics cover, on the phone's calendar. */
internal enum class StatsPeriod(val label: String) {
    MONTH("This month"), YEAR("This year"), ALL("All");

    fun of(trips: List<TripSummary>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<TripSummary> {
        val now = localTime(nowMs, zone)
        return trips.filter {
            val start = localTime(it.startedMs, zone)
            when (this) {
                ALL -> true
                YEAR -> start.year == now.year
                MONTH -> start.year == now.year && start.month == now.month
            }
        }
    }
}

private fun localTime(ms: Long, zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(ms).atZone(zone)

internal fun hourOfDay(ms: Long): Int = localTime(ms, ZoneId.systemDefault()).hour

internal fun dayName(ms: Long): String =
    localTime(ms, ZoneId.systemDefault()).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
