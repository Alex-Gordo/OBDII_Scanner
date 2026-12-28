package dev.is300h.obd.battery

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.AdapterVoltage
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class RestingVoltageTest {
    private fun history(vararg volts: Double) = volts.mapIndexed { day, v -> RestingVoltage(day.toLong(), "is300h_2019", v) }

    @Test
    fun theAdapterReplyIsRead() {
        assertEquals(12.4, AdapterVoltage.parse("ATRV\r12.4V\r\r>"))
        assertEquals(12.61, AdapterVoltage.parse("12.61 v\r\r>"))
        for (bad in listOf("0.0V", "?", "", "TIMEOUT", "OK", "24.1V")) assertNull(AdapterVoltage.parse(bad), bad)
    }

    @Test
    fun measuringDoesNotWakeTheCar() = runBlocking {
        val session = Elm327Session(MockObdTransport(VehicleProfiles.IS_300H_2019), CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        assertEquals(12.3, AdapterVoltage.read(session))
        assertEquals(12.3, AdapterVoltage.read(session))
        session.send("010C")
        assertEquals(14.2, AdapterVoltage.read(session))
        session.close()
    }

    @Test
    fun bandsChangeAtTheirLimits() {
        val expected = mapOf(12.7 to RestBand.GOOD, 12.4 to RestBand.GOOD, 12.39 to RestBand.WEAK, 12.1 to RestBand.WEAK, 12.09 to RestBand.LOW)
        for ((volts, band) in expected) assertEquals(band, RestBand.of(volts), "$volts V")
    }

    @Test
    fun oneBadDayIsNotATrend() {
        assertContains(RestingTrend.describe(history(12.6, 12.0)), "after 6 readings")
        assertContains(RestingTrend.describe(history(12.6, 12.6, 12.5, 12.6, 11.9, 12.6)), "Steady")
        assertContains(RestingTrend.describe(history(12.6, 12.6, 12.5, 12.4, 12.3, 12.3)), "Falling: 0.3 V")
    }

    @Test
    fun aSavedReadingReadsBack() {
        val reading = RestingVoltage(5, "es300h_2019", 12.35)
        assertEquals(reading, RestingVoltageCodec.decode(RestingVoltageCodec.encode(reading)))
        assertNull(RestingVoltageCodec.decode("5,es300h_2019"))
        assertNull(RestingVoltageCodec.decode("x,es300h_2019,12.3"))
    }
}
