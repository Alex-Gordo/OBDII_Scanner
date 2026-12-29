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

    private fun fill(next: CarInput, sec: Double, connected: Boolean = true) = hold.fill(next, connected, (sec * 1e9).toLong())

    @Test
    fun aMissedSpeedKeepsTheLastOneForAMoment() {
        assertSame(answered, fill(answered, 1.0))
        val held = fill(missed, 3.5)
        assertEquals(40f, held.speedKmh)
        assertSame(drive, held.drive)
        assertEquals("the rest is new", 1_600f, held.rpm)
        assertNull("too long", fill(missed, 4.1).speedKmh)
    }

    @Test
    fun withoutACarNothingIsHeld() {
        fill(answered, 1.0)
        assertSame(missed, fill(missed, 1.5, connected = false))
    }

    @Test
    fun nothingIsMadeUpBeforeTheFirstSpeed() = assertSame(missed, fill(missed, 1.0))
}
