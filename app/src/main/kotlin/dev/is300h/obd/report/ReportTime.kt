package dev.is300h.obd.report

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.ROOT)

/** Date and time on the phone's clock, such as "2026-12-28 07:05". */
internal fun reportTime(timestampMs: Long, zone: ZoneId = ZoneId.systemDefault()): String =
    FORMAT.format(Instant.ofEpochMilli(timestampMs).atZone(zone))
