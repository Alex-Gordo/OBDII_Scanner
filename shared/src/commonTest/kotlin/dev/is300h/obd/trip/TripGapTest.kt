package dev.is300h.obd.trip

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.test.Test
import kotlin.test.assertEquals

/** One sample per minute. The numbers in [minutes] count from the start of the trip. */
internal fun TripTracker.addMinutes(minutes: IntRange, sample: (atMs: Long) -> TripSample) = minutes.forEach { add(sample(it * 60_000L)) }

/** Android can pause the app during a drive. The trip must not fill the gap with a guess. */
class TripGapTest {
    private val driving = Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 60, fuelRateLph = 6.0)
    private val regen = HybridSnapshot(packCurrentA = -20.0, packVoltageV = 230.0)

    private fun trip(vararg minutes: Int) = TripTracker("g", "is300h_2019", 0).apply {
        for (minute in minutes) add(TripTracker.sampleFrom(minute * 60_000L, driving, regen))
    }.snapshot(60 * 60_000L, 7.0)

    @Test
    fun aPauseAddsNothing() {
        val before = trip(1, 2)
        val after = trip(1, 2, 12)
        assertEquals(2.0, before.distanceKm, 0.001)
        assertEquals(before.distanceKm, after.distanceKm, 0.0)
        assertEquals(before.fuelLiters, after.fuelLiters, 0.0)
        assertEquals(before.regenWh, after.regenWh)
        assertEquals(before.evTimeMs, after.evTimeMs)
        assertEquals(before.driving!!.movingMs, after.driving!!.movingMs)
    }

    @Test
    fun theTripGoesOnAfterThePause() {
        val summary = trip(1, 2, 12, 13)
        assertEquals(3.0, summary.distanceKm, 0.001)
        assertEquals(0.3, summary.fuelLiters, 0.001)
        assertEquals(20.0 * 230.0 * 3 / 60, summary.regenWh!!, 0.01)
    }
}
