package dev.is300h.obd.trip

import dev.is300h.obd.fuel.FuelCost
import kotlin.math.abs

/** Fuel used so far, from the fuel rate or, without one, from the air flow. */
internal class FuelMeter {
    var liters = 0.0
        private set
    var source = NO_SOURCE
        private set

    fun add(sample: TripSample, hours: Double) {
        when {
            sample.fuelRateLph != null -> {
                liters += sample.fuelRateLph * hours
                source = "015E fuel rate"
            }
            sample.mafGps != null -> {
                liters += FuelCost.litersPerHour(sample.mafGps) * hours
                if (source == NO_SOURCE) source = "0110 MAF estimate"
            }
        }
    }

    companion object {
        const val NO_SOURCE = "none"
    }
}

/**
 * Energy put back into the pack while coasting with the engine off. Pack readings can
 * arrive less often than the rest, so each covers the time since the last new one.
 */
internal class RegenMeter(startedMs: Long) {
    private var lastPackMs = startedMs
    private var total = 0.0
    private var samples = 0

    /** Null until the pack has charged at least once while coasting. */
    val wattHours: Double? get() = if (samples > 0) total else null

    /** Nothing is known about the time before [ms]. */
    fun skipTo(ms: Long) {
        lastPackMs = ms
    }

    fun add(sample: TripSample, coasting: Boolean) {
        if (!sample.packIsNew) return
        val packHours = (sample.timestampMs - lastPackMs).coerceAtLeast(0) / 3_600_000.0
        lastPackMs = sample.timestampMs
        val current = sample.packCurrentA
        val volts = sample.packVoltageV
        if (current != null && volts != null && current < -0.5 && coasting) {
            total += abs(current) * volts * packHours
            samples++
        }
    }
}
