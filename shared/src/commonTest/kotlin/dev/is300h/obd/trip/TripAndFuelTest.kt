package dev.is300h.obd.trip

import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TripAndFuelTest {
    @Test
    fun evModeWhenRpmZeroWhileMoving() {
        val trip = TripTracker("t1", "is300h_2019", 0)
        trip.add(TripSample(0, rpm = 0.0, speedKmh = 36, fuelRateLph = 0.0, mafGps = null, packCurrentA = -10.0, packVoltageV = 230.0, socPercent = 55.0))
        trip.add(TripSample(3_600_000, rpm = 0.0, speedKmh = 36, fuelRateLph = 0.0, mafGps = null, packCurrentA = -10.0, packVoltageV = 230.0, socPercent = 56.0))
        val summary = trip.snapshot(3_600_000, 7.0)
        assertEquals(100.0, summary.evTimePct, 0.1)
        assertTrue(summary.distanceKm > 30)
        assertTrue((summary.regenWh ?: 0.0) > 0)
    }

    @Test
    fun fuelCostUsesEditablePrice() {
        val trip = TripTracker("t2", "generic", 0)
        trip.add(TripSample(0, 1200.0, 50, fuelRateLph = 2.0, mafGps = null, packCurrentA = null, packVoltageV = null, socPercent = null))
        trip.add(TripSample(3_600_000, 1200.0, 50, fuelRateLph = 2.0, mafGps = null, packCurrentA = null, packVoltageV = null, socPercent = null))
        val summary = trip.snapshot(3_600_000, FuelSettings.PLACEHOLDER_PRICE_ILS)
        assertEquals(2.0, summary.fuelLiters, 0.05)
        assertEquals(14.0, summary.fuelCostIls!!, 0.4)
        val csv = FuelCost.yearlyCsv(listOf(summary), 2026, FuelSettings())
        assertTrue(csv.contains("TOTAL"))
        assertTrue(csv.contains("Placeholder"))
    }

    @Test
    fun tripStopsAddingWhenReadingsStop() {
        val hour = 3_600_000L
        val trip = TripTracker("t3", "generic", 0)
        val pids = listOf(0x0C to 1200.0, 0x0D to 50.0, 0x5E to 2.0, 0x10 to 5.0)
        val live = pids.fold(Mode01Decoder.LiveSample()) { s, (pid, v) -> Mode01Decoder.apply(s, pid, v) }
        trip.add(TripTracker.sampleFrom(hour, live, HybridSnapshot()))
        val before = trip.snapshot(hour, 7.0)
        assertEquals(50.0, before.distanceKm, 0.01)

        val silent = pids.fold(live) { s, (pid, _) -> Mode01Decoder.apply(s, pid, null) }
        trip.add(TripTracker.sampleFrom(2 * hour, silent, HybridSnapshot()))
        val after = trip.snapshot(2 * hour, 7.0)
        assertEquals(before.distanceKm, after.distanceKm, 0.0)
        assertEquals(before.fuelLiters, after.fuelLiters, 0.0)
    }

    @Test
    fun repeatedPackReadingsDoNotChangeTheRegenEstimate() {
        val minute = 60_000L
        val live = Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 40)
        val regen = HybridSnapshot(packCurrentA = -20.0, packVoltageV = 230.0)
        val drive = HybridSnapshot(packCurrentA = 30.0, packVoltageV = 230.0)
        val trip = TripTracker("t4", "is300h_2019", 0)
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
    fun yearlyTotalIsTheSumOfTheRows() {
        fun trip(id: String, price: Double) = TripTracker(id, "generic", 0).apply {
            add(TripSample(3_600_000, 1200.0, 50, fuelRateLph = 2.0, mafGps = null, packCurrentA = null, packVoltageV = null, socPercent = null))
        }.snapshot(3_600_000, price)
        val csv = FuelCost.yearlyCsv(listOf(trip("a", 7.0), trip("b", 8.0)), 2026, FuelSettings(9.0, priceIsPlaceholder = false))
        val rows = csv.lines().drop(2).map { it.split(',') }
        assertEquals(listOf("7.00", "8.00", ""), rows.map { it[5] })
        assertEquals(30.0, rows.last()[6].toDouble(), 0.001)
        assertTrue(!csv.contains("Placeholder"))
    }

    @Test
    fun chargingFromTheEngineIsNotRegen() {
        fun regen(rpm: Double?, speed: Int) = TripTracker("r", "is300h_2019", 0).apply {
            add(TripSample(3_600_000, rpm, speed, null, null, packCurrentA = -10.0, packVoltageV = 230.0, socPercent = null))
        }.snapshot(3_600_000, null).regenWh
        assertEquals(2300.0, regen(0.0, 40)!!, 0.1)
        assertEquals(null, regen(1300.0, 40))
        assertEquals(null, regen(1300.0, 0))
        assertEquals(null, regen(null, 40))
    }
}
