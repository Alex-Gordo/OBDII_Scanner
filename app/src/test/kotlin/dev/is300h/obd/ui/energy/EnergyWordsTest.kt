package dev.is300h.obd.ui.energy

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.PowerFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** The page must not state what the car did not report. */
class EnergyWordsTest {
    private fun text(rpm: Double?, kmh: Int?, amps: Double?, torque: Double? = 0.0): String {
        val live = Mode01Decoder.LiveSample(rpm = rpm, speedKmh = kmh)
        val hybrid = HybridSnapshot(packCurrentA = amps, mg2TorqueNm = torque)
        return energyWords(PowerFlow.compute(live, hybrid), live, hybrid).text
    }

    @Test
    fun missingValuesAreNotTakenForZero() {
        assertFalse(text(1500.0, null, 0.5).contains("still"))
        assertFalse(text(null, null, 0.5).contains("still"))
        assertFalse(text(1800.0, 90, null).contains("rests"))
        assertFalse(text(null, 50, 20.0).contains("engine is off"))
        assertFalse(text(null, 50, 0.5).contains("without power"))
        assertFalse(text(1500.0, null, -10.0).contains("still"))
    }

    @Test
    fun aMissingEngineSpeedIsNotAStoppedEngine() {
        val unknown = "The car has not reported enough to tell what drives it."
        for (torque in listOf(40.0, 0.0, null)) assertEquals(unknown, text(null, 60, -20.0, torque))
        assertEquals(unknown, text(null, 60, null, 0.0))
        assertEquals(unknown, text(null, 60, 20.0, 0.0))
        assertEquals(unknown, text(1500.0, null, -20.0, -40.0))
        assertEquals("You slow down, and the wheels charge the battery.", text(null, 60, -20.0, -40.0))
        assertFalse(text(0.0, 60, null, 0.0).contains("battery alone"))
    }

    @Test
    fun knownValuesAreNamed() {
        assertEquals("The engine runs while the car stands still.", text(1200.0, 0, 5.0))
        assertEquals("The car stands still. The engine is off.", text(0.0, 0, 0.5))
        assertEquals("The engine drives the car. The battery rests.", text(1800.0, 100, 0.5))
        assertEquals("Driving on the battery alone. The engine is off.", text(0.0, 50, 20.0))
    }
}
