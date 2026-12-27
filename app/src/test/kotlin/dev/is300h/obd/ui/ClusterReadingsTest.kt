package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.pid.Mode01Decoder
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
        listOf(reading.coolantC, reading.fuelPct, reading.soc, reading.volts, reading.packKw, reading.odometerKm, reading.outsideC, reading.tripKm)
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
    fun aNewCodeLightsOnlyTheEngineLamp() {
        val state = ObdUiState(connectedName = "Veepeak", alerts = listOf(AlertEvent(AlertKind.NEW_DTC, "New code", "P0A80", 0L)))
        val reading = liveReading(state, "08:15")
        assertTrue(reading.warnCheckEngine)
        assertFalse(reading.warnBattery)
        assertFalse(reading.warnCoolant)
        assertEquals("HIGH", reading.alerts.single().severity)
    }

    @Test
    fun theDemoDriveIsMarkedAsDemo() {
        for (second in 0..32) {
            val reading = demoReading(second.toFloat())
            assertTrue(reading.demo)
            assertTrue(reading.rpm in 0f..8_000f)
        }
    }

    @Test
    fun theDemoDriveHasNoSpeedJumps() {
        val speeds = (0..540).map { demoReading(it * 0.1f).speedKmh }
        assertTrue(speeds.zipWithNext().all { (a, b) -> kotlin.math.abs(b - a) < 2f })
    }

    @Test
    fun theDialShowsTheSimulatedGearWhileMoving() {
        val moving = liveReading(ObdUiState(connectedName = "Veepeak", live = Mode01Decoder.LiveSample(speedKmh = 40)), "08:15")
        assertEquals("D3", withGear(moving, ObdUiState(), 3).gear)
        assertEquals("D", withGear(moving, ObdUiState(), 0).gear)
        assertEquals("P", withGear(demoReading(0f), ObdUiState(), 1).gear)
    }

    @Test
    fun demoRevMovesTheSpeedOnlyWithoutACar() {
        val state = ObdUiState(connectedName = "Veepeak", live = Mode01Decoder.LiveSample(speedKmh = 0), engineDemoSpeedKmh = 80f)
        assertEquals(0f, withGear(liveReading(state, "08:15"), state, 3).speedKmh)
        assertEquals(80f, withGear(demoReading(0f), state, 3).speedKmh)
    }
}
