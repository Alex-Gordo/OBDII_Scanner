package dev.is300h.obd.trip

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class TripDrivingTest {
    private fun sample(ms: Long, speed: Int?, counter: Int? = null, speedAtMs: Long = ms) = TripSample(
        ms, rpm = 0.0, speedKmh = speed, fuelRateLph = null, mafGps = null, packCurrentA = null, packVoltageV = null,
        socPercent = null, speedAtMs = speedAtMs, counterKm = counter,
    )

    private fun trip(vararg samples: TripSample) = TripTracker("t", "generic", 0).apply { samples.forEach(::add) }.snapshot(60_000, 7.0)

    @Test
    fun movingAndStandingTimeAreSeparateAndSilenceIsNeither() {
        val driving = trip(sample(1_000, 0), sample(3_000, 30), sample(6_000, null), sample(7_000, 0)).driving!!
        assertEquals(2_000, driving.movingMs)
        assertEquals(2_000, driving.standingMs)
        assertEquals(30, driving.topSpeedKmh)
    }

    @Test
    fun accelerationIsMeasuredOverThreeSecondsFromWhenTheSpeedWasRead() {
        // The second reading was taken at 5 s, though its round ended at 9 s.
        val driving = trip(sample(1_000, 0), sample(9_000, 40, speedAtMs = 5_000), sample(10_000, 10, speedAtMs = 9_000)).driving!!
        assertEquals(10.0, driving.hardestAccel!!, 0.01)
        assertEquals(7.5, driving.hardestBrake!!, 0.01)
    }

    @Test
    fun aWrongReadingOrAGapIsNoRecord() {
        assertNull(trip(sample(1_000, 0), sample(4_000, 200)).driving!!.hardestAccel)
        assertNull(trip(sample(1_000, 0), sample(20_000, 90)).driving!!.hardestAccel)
        assertNull(trip(sample(1_000, 0), sample(2_000, null), sample(4_000, 40)).driving!!.hardestAccel)
    }

    @Test
    fun theCounterStartsAgainWhenCodesAreCleared() {
        val driving = trip(sample(1_000, 50, 900), sample(2_000, 50, 901), sample(3_000, 50, 0), sample(4_000, 50, 2)).driving!!
        assertEquals(0 to 2, driving.counterStartKm to driving.counterEndKm)
        assertNull(trip(sample(1_000, 50, 65_535)).driving!!.counterStartKm)
    }

    @Test
    fun drivingIsSavedAndOldLinesStillLoad() {
        val saved = trip(sample(1_000, 0, 12), sample(5_000, 40, 13))
        val line = TripCodec.encode(saved)
        assertEquals(TripCodec.header().split(',').size, line.split(',').size)
        assertEquals(saved.driving, TripCodec.decode(line)!!.driving)
        val old = TripCodec.decode(line.split(',').take(14).joinToString(","))
        assertNull(assertNotNull(old).driving)
    }

    @Test
    fun aTripWithoutAFuelReadingHasNoCost() {
        val silent = trip(sample(1_000, 50))
        assertEquals(false, silent.fuelKnown)
        assertNull(silent.fuelCostIls)
    }
}
