package dev.is300h.obd.stats

import dev.is300h.obd.trip.TripDriving
import dev.is300h.obd.trip.TripSummary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DrivingStatsTest {
    private val minute = 60_000L

    private fun trip(
        startMin: Long, endMin: Long, km: Double, fuel: Double? = km / 20, car: String = "a", counter: Pair<Int, Int>? = null,
    ) = TripSummary(
        "$car$startMin", car, startMin * minute, endMin * minute, (endMin - startMin) * minute, km, 0, 0.0, 50.0, 40.0, null, "",
        fuel ?: 0.0, if (fuel == null) "none" else "015E fuel rate", null, null, null,
        TripDriving(minute, minute, km.toInt(), null, null, counter?.first, counter?.second),
    )

    private fun stats(vararg trips: TripSummary) = DrivingStats.of(trips.toList(), trips.toList(), 7.0)

    @Test
    fun aShortBreakIsTheSameJourneyButNotForAnotherCar() {
        val drive = listOf(trip(0, 10, 8.0), trip(14, 20, 5.0))
        assertEquals(13.0, Journey.join(drive).single().distanceKm)
        assertEquals(2, Journey.join(listOf(trip(0, 10, 8.0), trip(16, 20, 5.0))).size)
        assertEquals(2, Journey.join(listOf(trip(0, 10, 8.0), trip(14, 20, 5.0, car = "b"))).size)
        assertEquals(0, Journey.join(listOf(trip(0, 10, 0.1))).size)
    }

    @Test
    fun kmWithoutFuelDoNotMakeTheCarLookThrifty() {
        val stats = stats(trip(0, 60, 100.0, fuel = 5.0), trip(600, 660, 100.0, fuel = null))
        assertEquals(5.0, stats.consumption!!, 0.001)
        assertEquals(200.0, stats.distanceKm)
        assertEquals(100.0, stats.fuelKnownKm)
        assertEquals(35.0, stats.fuelCostIls!!, 0.001)
        assertEquals(80.0, stats.engineOffKm, 0.001)
        assertNull(stats(trip(0, 60, 100.0, fuel = null)).fuelLiters)
    }

    @Test
    fun theCarsCounterShowsKmDrivenWithoutTheApp() {
        val first = trip(0, 60, 50.0, counter = 100 to 150)
        val next = trip(600, 660, 20.0, counter = 180 to 200)
        assertEquals(30, stats(first, next).missedKm)
        // The trip before belongs to last month, but the gap ends in this one.
        assertEquals(30, DrivingStats.of(listOf(next), listOf(first, next), 7.0).missedKm)
        assertNull(stats(first).missedKm)
    }

    @Test
    fun aClearedOrForeignCounterSaysNothing() {
        val first = trip(0, 60, 50.0, counter = 100 to 150)
        assertNull(stats(first, trip(600, 660, 20.0, counter = 3 to 20)).missedKm)
        assertNull(stats(first, trip(600, 660, 20.0, counter = 90_000 to 90_020)).missedKm)
    }

    @Test
    fun recordsNameTheRightTrip() {
        val stats = stats(trip(0, 60, 90.0, fuel = 6.0), trip(600, 660, 20.0, fuel = 0.8), trip(900, 910, 2.0, fuel = 0.0))
        assertEquals(0, stats.longest!!.startedMs)
        assertEquals(600 * minute, stats.thriftiest!!.startedMs)
        assertEquals(DrivingStats.Record(90.0, 0), stats.topSpeed)
        assertNull(stats.hardestAccel)
    }

    @Test
    fun factsNeedEnoughTrips() {
        val few = arrayOf(trip(0, 60, 10.0))
        assertEquals(2, DrivingFacts.of(stats(*few), few.toList(), { 8 }, { "Sunday" }).size)
        val many = Array(5) { trip(it * 600L, it * 600L + 60, 10.0) }
        val facts = DrivingFacts.of(stats(*many), many.toList(), { 23 }, { "Sunday" })
        assertTrue("You start most often between 23:00 and 00:00: 5 trips." in facts, "$facts")
        assertTrue("Sunday is the day you drive the most: 50 km in all." in facts, "$facts")
        assertEquals("1 h 05 min", DrivingFacts.duration(65 * minute))
    }

    @Test
    fun theExampleFillsEveryNumber() {
        val trips = SampleTrips.before(1_800_000_000_000, "a")
        val stats = DrivingStats.of(trips, trips, 7.0)
        assertTrue(stats.journeys > 40 && stats.missedKm!! > 0 && stats.hardestAccel != null && stats.thriftiest != null, "$stats")
    }
}
