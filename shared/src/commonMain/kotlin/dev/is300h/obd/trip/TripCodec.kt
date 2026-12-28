package dev.is300h.obd.trip

object TripCodec {
    fun header(): String =
        "id,profile,started_ms,ended_ms,duration_ms,distance_km,ev_time_pct,ev_distance_pct,regen_wh,fuel_l,fuel_source,fuel_cost_ils,soc_start,soc_end," +
            TripDriving.HEADER

    fun encode(t: TripSummary): String = listOf(
        t.id,
        t.profileId,
        t.startedMs,
        t.endedMs,
        t.durationMs,
        fmt(t.distanceKm),
        fmt(t.evTimePct),
        fmt(t.evDistancePct),
        t.regenWh?.let { fmt(it) } ?: "",
        fmt(t.fuelLiters),
        t.fuelSource.replace(',', ';'),
        t.fuelCostIls?.let { fmt(it) } ?: "",
        t.socStart?.let { fmt(it) } ?: "",
        t.socEnd?.let { fmt(it) } ?: "",
    ).plus(t.driving?.encode().orEmpty()).joinToString(",")

    fun decode(line: String): TripSummary? {
        val p = line.split(',')
        if (p.size < 12) return null
        return TripSummary(
            id = p[0],
            profileId = p[1],
            startedMs = p[2].toLongOrNull() ?: return null,
            endedMs = p[3].toLongOrNull() ?: return null,
            durationMs = p[4].toLongOrNull() ?: 0,
            distanceKm = p[5].toDoubleOrNull() ?: 0.0,
            evTimeMs = 0,
            evDistanceKm = 0.0,
            evTimePct = p[6].toDoubleOrNull() ?: 0.0,
            evDistancePct = p[7].toDoubleOrNull() ?: 0.0,
            regenWh = p[8].toDoubleOrNull(),
            regenNote = "",
            fuelLiters = p[9].toDoubleOrNull() ?: 0.0,
            fuelSource = p[10],
            fuelCostIls = p[11].toDoubleOrNull(),
            socStart = p.getOrNull(12)?.toDoubleOrNull(),
            socEnd = p.getOrNull(13)?.toDoubleOrNull(),
            driving = TripDriving.decode(p.drop(14)),
        )
    }

    fun weeklyTrend(trips: List<TripSummary>): List<Pair<Long, Double>> {
        return trips.groupBy { it.startedMs / (7L * 24 * 3_600_000) }
            .entries
            .sortedBy { it.key }
            .map { (week, list) ->
                val dist = list.sumOf { it.distanceKm }
                val ev = if (dist > 0) list.sumOf { it.evDistanceKm.let { d -> if (d > 0) d else it.distanceKm * it.evDistancePct / 100.0 } } / dist * 100.0
                else list.map { it.evTimePct }.average().let { if (it.isNaN()) 0.0 else it }
                week to ev
            }
    }

    private fun fmt(v: Double): String = ((kotlin.math.round(v * 1000.0)) / 1000.0).toString()
}
