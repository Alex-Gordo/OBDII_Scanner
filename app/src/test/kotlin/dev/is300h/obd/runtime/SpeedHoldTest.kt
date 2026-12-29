package dev.is300h.obd.runtime

import dev.is300h.obd.audio.EngineDrive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** One missed answer from the car must not cut the engine sound off. */
class SpeedHoldTest {
    private val hold = SpeedHold()
    private val drive = EngineDrive(40f, null, 0f)
    private val answered = CarInput(1_500f, 40f, 0.3f, drive)
    private val missed = CarInput(1_600f, null, 0.4f, null)

    private fun fill(next: CarInput, sec: Double, car: String? = "Veepeak") = hold.fill(next, car, (sec * 1e9).toLong())

    @Test
    fun aMissedSpeedKeepsTheLastOneForAMoment() {
        assertSame(answered, fill(answered, 1.0))
        // A steady speed is not reported again, so the last one may be old.
        val held = fill(missed, 60.0)
        assertEquals(40f, held.speedKmh)
        assertSame(drive, held.drive)
        assertEquals("the rest is new", 1_600f, held.rpm)
        assertEquals(40f, fill(missed, 62.9).speedKmh)
        assertNull("further misses do not extend it", fill(missed, 63.1).speedKmh)
        fill(answered, 70.0)
        assertEquals(40f, fill(missed, 72.0).speedKmh)
    }

    @Test
    fun aSpeedDoesNotOutliveItsConnection() {
        fill(answered, 1.0)
        assertSame(missed, fill(missed, 1.5, car = null))
        assertSame("the same adapter again", missed, fill(missed, 2.0))
        fill(answered, 3.0)
        assertSame("another adapter", missed, fill(missed, 3.5, car = "Other"))
    }

    @Test
    fun theDemoDriveIsNotHeldForTheFirstCar() {
        fill(answered, 1.0, car = null)
        assertSame(missed, fill(missed, 1.5))
    }
}
