package dev.is300h.obd.trip

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.math.abs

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
)

class TripTracker(
    val id: String,
    val profileId: String,
    val startedMs: Long,
) {
    private var lastMs: Long = startedMs
    private var lastPackMs: Long = startedMs
    private var distanceKm = 0.0
    private var evTimeMs = 0L
    private var evDistanceKm = 0.0
    private var movingTimeMs = 0L
    private var fuelLiters = 0.0
    private var fuelSource = "none"
    private var regenWh = 0.0
    private var regenSamples = 0
    private var socStart: Double? = null
    private var socEnd: Double? = null
    private var lastSoc: Double? = null

    fun add(sample: TripSample) {
        val dtMs = (sample.timestampMs - lastMs).coerceAtLeast(0)
        lastMs = sample.timestampMs
        val hours = dtMs / 3_600_000.0
        val speed = sample.speedKmh ?: 0
        val rpm = sample.rpm
        if (speed > 0) {
            val dKm = speed * (dtMs / 3_600_000.0)
            distanceKm += dKm
            movingTimeMs += dtMs
            val engineOff = rpm != null && rpm < ENGINE_OFF_RPM
            if (engineOff) {
                evTimeMs += dtMs
                evDistanceKm += dKm
            }
        }
        when {
            sample.fuelRateLph != null -> {
                fuelLiters += sample.fuelRateLph * hours
                fuelSource = "015E fuel rate"
            }
            sample.mafGps != null -> {
                // Gasoline: ~14.7 AFR, density ~0.745 kg/L. Estimate only.
                val litersPerHour = (sample.mafGps * 3600.0) / (14.7 * 745.0)
                fuelLiters += litersPerHour * hours
                if (fuelSource == "none") fuelSource = "0110 MAF estimate"
            }
        }
        // Pack readings can arrive less often than the rest, so they cover the time since the last new one.
        if (sample.packIsNew) {
            val packHours = (sample.timestampMs - lastPackMs).coerceAtLeast(0) / 3_600_000.0
            lastPackMs = sample.timestampMs
            val current = sample.packCurrentA
            val volts = sample.packVoltageV
            val coasting = speed > 0 && rpm != null && rpm < ENGINE_OFF_RPM
            if (current != null && volts != null && current < -0.5 && coasting) {
                regenWh += abs(current) * volts * packHours
                regenSamples++
            }
        }
        if (sample.socPercent != null) {
            if (socStart == null) socStart = sample.socPercent
            socEnd = sample.socPercent
            lastSoc = sample.socPercent
        }
    }

    fun snapshot(endedMs: Long, pricePerLiterIls: Double?): TripSummary {
        val duration = (endedMs - startedMs).coerceAtLeast(0)
        val evTimePct = if (movingTimeMs > 0) evTimeMs * 100.0 / movingTimeMs else 0.0
        val evDistPct = if (distanceKm > 0) evDistanceKm * 100.0 / distanceKm else 0.0
        val regen = if (regenSamples > 0) regenWh else null
        val cost = pricePerLiterIls?.let { fuelLiters * it }
        return TripSummary(
            id = id,
            profileId = profileId,
            startedMs = startedMs,
            endedMs = endedMs,
            durationMs = duration,
            distanceKm = distanceKm,
            evTimeMs = evTimeMs,
            evDistanceKm = evDistanceKm,
            evTimePct = evTimePct,
            evDistancePct = evDistPct,
            regenWh = regen,
            regenNote = if (regen != null) {
                "Regen Wh ≈ ∫ |I|·V dt while moving, engine off, and pack current < 0. Community PIDs, unverified."
            } else {
                "Regen not estimated (pack current/voltage unavailable)."
            },
            fuelLiters = fuelLiters,
            fuelSource = fuelSource,
            fuelCostIls = cost,
            socStart = socStart,
            socEnd = socEnd ?: lastSoc,
        )
    }

    companion object {
        private const val ENGINE_OFF_RPM = 50.0

        fun sampleFrom(
            nowMs: Long,
            live: Mode01Decoder.LiveSample,
            hybrid: HybridSnapshot,
            packIsNew: Boolean = true,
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
        )
    }
}

object TripCodec {
    fun header(): String =
        "id,profile,started_ms,ended_ms,duration_ms,distance_km,ev_time_pct,ev_distance_pct,regen_wh,fuel_l,fuel_source,fuel_cost_ils,soc_start,soc_end"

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
    ).joinToString(",")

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
