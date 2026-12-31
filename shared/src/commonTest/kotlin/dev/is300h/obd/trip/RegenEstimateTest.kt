package dev.is300h.obd.trip

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.test.Test
import kotlin.test.assertEquals

class RegenEstimateTest {
    @Test
    fun repeatedPackReadingsDoNotChangeTheRegenEstimate() {
        val minute = 60_000L
        val live = Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 40)
        val regen = HybridSnapshot(packCurrentA = -20.0, packVoltageV = 230.0)
        val drive = HybridSnapshot(packCurrentA = 30.0, packVoltageV = 230.0)
        val trip = TripTracker("t4", "is300h_2019", 0)
        trip.addMinutes(1..3) { TripTracker.sampleFrom(it, live, regen, packIsNew = false) }
        trip.add(TripTracker.sampleFrom(4 * minute, live, regen))
        for (i in 5..7) trip.add(TripTracker.sampleFrom(i * minute, live, regen, packIsNew = false))
        // The next real reading shows the pack driving the car, so the repeats must not have counted.
        trip.add(TripTracker.sampleFrom(8 * minute, live, drive))
        val summary = trip.snapshot(8 * minute, null)
        assertEquals(20.0 * 230.0 * 4 / 60, summary.regenWh!!, 0.01)
        assertEquals(40.0 * 8 / 60, summary.distanceKm, 0.001)
    }

    @Test
    fun aNewPackReadingCoversTheTimeSinceTheLastOne() {
        val minute = 60_000L
        val live = Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 40)
        val regen = HybridSnapshot(packCurrentA = -20.0, packVoltageV = 230.0)
        val trip = TripTracker("t5", "is300h_2019", 0)
        trip.add(TripTracker.sampleFrom(1 * minute, live, regen))
        for (i in 2..4) trip.add(TripTracker.sampleFrom(i * minute, live, regen, packIsNew = false))
        trip.add(TripTracker.sampleFrom(5 * minute, live, regen))
        assertEquals(20.0 * 230.0 * 5 / 60, trip.snapshot(5 * minute, null).regenWh!!, 0.01)
    }

    @Test
    fun chargingFromTheEngineIsNotRegen() {
        fun regen(rpm: Double?, speed: Int) = TripTracker("r", "is300h_2019", 0).apply {
            addMinutes(1..60) { TripSample(it, rpm, speed, null, null, packCurrentA = -10.0, packVoltageV = 230.0, socPercent = null) }
        }.snapshot(3_600_000, null).regenWh
        assertEquals(2300.0, regen(0.0, 40)!!, 0.1)
        assertEquals(null, regen(1300.0, 40))
        assertEquals(null, regen(1300.0, 0))
        assertEquals(null, regen(null, 40))
    }
}
