package dev.is300h.obd.ui

import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.lfa.ClusterReading

private const val LOOP_SEC = 26f

/** Litres per hour for each r/min of the made-up engine. */
private const val DEMO_LPH_PER_RPM = 0.0015

/** Seconds and km/h: electric pull-away, hard acceleration, cruise, brake to a stop. No jumps, so gears can follow it. */
private val SPEED = listOf(0f to 0f, 2f to 0f, 5f to 24f, 9f to 66f, 14f to 104f, 17f to 104f, 24f to 0f, LOOP_SEC to 0f)

/** A short looping drive for the dial before any adapter has connected. */
internal fun demoReading(t: Float): ClusterReading {
    val phase = t % LOOP_SEC
    val speed = speedAt(phase)
    val (rpm, kw) = when {
        phase < 2f -> 0f to 0f
        phase < 5f -> 0f to 8f
        phase < 14f -> (1_400f + 4_200f * (phase - 5f) / 9f) to 18f
        phase < 17f -> 1_700f to 5f
        phase < 24f -> 0f to -12f
        else -> 0f to 0f
    }
    return ClusterReading(
        rpm = rpm,
        speedKmh = speed,
        packKw = kw,
        fuelNow = FuelCost.litersPer100Km(rpm * DEMO_LPH_PER_RPM, null, speed.toInt())?.toFloat(),
        gear = if (speed < 1f) "P" else "D",
        connected = true,
        demo = true,
    )
}

/**
 * Adds the simulated [gear] to the dial, 0 for none. Demo rev also moves the speed, but only on
 * the offline demo dial: a connected car always shows its own speed.
 */
internal fun withGear(reading: ClusterReading, state: ObdUiState, gear: Int): ClusterReading {
    if (gear == 0) return reading
    val speed = state.engineDemoSpeedKmh?.takeIf { reading.demo } ?: reading.speedKmh
    return reading.copy(speedKmh = speed, gear = if (speed < 1f) reading.gear else "D$gear")
}

private fun speedAt(phase: Float): Float {
    val end = SPEED.indexOfFirst { phase < it.first }
    val (t0, v0) = SPEED[end - 1]
    val (t1, v1) = SPEED[end]
    return v0 + (v1 - v0) * (phase - t0) / (t1 - t0)
}
