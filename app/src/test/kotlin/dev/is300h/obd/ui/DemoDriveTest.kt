package dev.is300h.obd.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/** The drive the dial plays while no car is connected. */
class DemoDriveTest {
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
}
