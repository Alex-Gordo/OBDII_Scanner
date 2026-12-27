package dev.is300h.obd.ui

import dev.is300h.obd.pid.Mode01Decoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the simulated gears and the demo drive add to the dial. */
class SimulatedGearReadingTest {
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
