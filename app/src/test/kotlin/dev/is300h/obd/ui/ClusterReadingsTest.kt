package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.trip.TripSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClusterReadingsTest {
    @Test
    fun aSilentCarShowsNoValuesAtAll() {
        val reading = liveReading(ObdUiState(connectedName = "Veepeak"), "08:15")
        assertEquals("—", reading.speedText)
        assertEquals("—", reading.rpmText)
        assertEquals("—", reading.gear)
        listOf(reading.coolantC, reading.fuelPct, reading.soc, reading.volts, reading.packKw, reading.odometerKm, reading.fuelNow, reading.avgKmh, reading.tripCost, reading.evKm, reading.tripKm)
            .forEach { assertNull(it) }
        assertTrue(reading.alerts.isEmpty())
        assertTrue(reading.blocks.isEmpty())
        assertFalse(reading.demo)
        assertFalse("an unknown rpm is not EV", reading.ev)
    }

    @Test
    fun aLostLinkIsNeitherConnectedNorDemo() {
        val reading = liveReading(ObdUiState(connectedName = null), "08:15")
        assertFalse(reading.connected)
        assertFalse(reading.demo)
        assertEquals("—", reading.speedText)
    }

    @Test
    fun liveValuesReachTheDial() {
        val state = ObdUiState(
            connectedName = "Veepeak",
            live = Mode01Decoder.LiveSample(rpm = 1800.0, speedKmh = 52, coolantC = 107, controlModuleVoltage = 11.8),
        )
        val reading = liveReading(state, "08:15")
        assertEquals("52", reading.speedText)
        assertEquals("1800", reading.rpmText)
        assertTrue(reading.warnCoolant)
        assertTrue(reading.warnBattery)
        assertFalse(reading.warnCheckEngine)
    }

    @Test
    fun parkedOnlySoundNeedsAKnownSpeed() {
        val moving = Mode01Decoder.LiveSample(speedKmh = 52)
        assertEquals("no car yet", 0f, engineSpeed(ObdUiState()))
        assertEquals(52f, engineSpeed(ObdUiState(connectedName = "Veepeak", live = moving)))
        assertNull("no reply", engineSpeed(ObdUiState(connectedName = "Veepeak")))
        assertNull("lost link", engineSpeed(ObdUiState(linkLost = true, live = moving)))
    }

    @Test
    fun aStandingCarHasNoGearBecauseItIsNotRead() {
        val live = Mode01Decoder.LiveSample(speedKmh = 0)
        assertEquals("—", liveReading(ObdUiState(connectedName = "Veepeak", live = live), "08:15").gear)
    }

    @Test
    fun theEngineLampFollowsTheCarsOwnLight() {
        val code = listOf(AlertEvent(AlertKind.NEW_DTC, "New code", "P0171", 0L, "P0171"))
        fun reading(light: Boolean?, alerts: List<AlertEvent>) = liveReading(ObdUiState(checks = CarChecks(light), alerts = alerts), "")
        val suspected = reading(false, code)
        assertFalse(suspected.warnCheckEngine)
        assertEquals("the code stays listed", 1, suspected.alerts.size)
        val unexplained = reading(true, emptyList())
        assertTrue(unexplained.warnCheckEngine)
        assertEquals("Engine light on", unexplained.alerts.single().title)
        assertEquals("New code", reading(true, code).alerts.single().title)
    }

    @Test
    fun theLightIsHappeningNowOnlyWhileTheCarAnswers() {
        val answering = ObdUiState(connectedName = "Veepeak", live = Mode01Decoder.LiveSample(rpm = 900.0), checks = CarChecks(true))
        fun seen(state: ObdUiState) = liveReading(state, "").alerts.single().seen
        assertEquals("Happening now", seen(answering))
        assertEquals("On when the car last answered", seen(answering.withoutLiveReadings()))
        assertEquals("On when the car last answered", seen(answering.withoutLiveReadings().copy(connectedName = null)))
    }

    @Test
    fun aNewCodeLightsOnlyTheEngineLamp() {
        val state = ObdUiState(connectedName = "Veepeak", alerts = listOf(AlertEvent(AlertKind.NEW_DTC, "New code", "P0A80", 0L)))
        val reading = liveReading(state, "08:15")
        assertTrue(reading.warnCheckEngine)
        assertFalse(reading.warnBattery)
        assertFalse(reading.warnCoolant)
        assertEquals("HIGH", reading.alerts.single().severity)
    }

    @Test
    fun theElectricShareWaitsForTheTripToStart() {
        fun share(km: Double) = liveReading(ObdUiState(tripLive = trip(km)), "").evShare
        assertNull(share(0.0))
        assertNull(share(0.049))
        assertEquals(40f, share(0.05))
    }

    private fun trip(km: Double) = TripSummary(
        id = "t", profileId = "p", startedMs = 0, endedMs = 60_000, durationMs = 60_000, distanceKm = km, evTimeMs = 0, evDistanceKm = km * 0.4,
        evTimePct = 0.0, evDistancePct = 40.0, regenWh = null, regenNote = "", fuelLiters = 0.0, fuelSource = "", fuelCostIls = null, socStart = null, socEnd = null,
    )
}
