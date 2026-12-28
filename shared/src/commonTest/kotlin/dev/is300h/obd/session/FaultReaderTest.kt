package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.FaultStatus
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class FaultReaderTest {
    private fun read(car: MockObdTransport): FaultReport = runBlocking {
        val session = Elm327Session(car, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        FaultReader(session).read(VehicleProfiles.IS_300H_2019, nowMs = 5, demo = true).also { session.close() }
    }

    @Test
    fun aStoredCodeComesWithItsMoment() {
        val car = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = listOf(0x0420, 0x0171))
        val report = read(car)
        assertEquals(true, report.lightOn)
        assertEquals(listOf("P0420", "P0171"), report.faults.map { it.code })
        assertTrue(report.faults.all { it.status == FaultStatus.CONFIRMED })
        val frame = report.frames.single()
        assertEquals("P0420", frame.code)
        assertEquals(62, frame.values.speedKmh)
        assertEquals(2140.0, frame.values.rpm)
        assertNull(frame.values.fuelLevelPct, "this car does not save it")
        assertEquals(37, report.kmWithLight)
        assertEquals(1234, report.kmSinceClear)
        assertEquals(41, report.warmUpsSinceClear)
        assertEquals(emptyList(), report.unfinishedTests)
        assertEquals(listOf(0x0420, 0x0171), car.storedCodes, "reading must not clear anything")
    }

    @Test
    fun aHealthyCarHasNothingToExplain() {
        val report = read(MockObdTransport(VehicleProfiles.IS_300H_2019))
        assertEquals(false, report.lightOn)
        assertTrue(report.faults.isEmpty() && report.frames.isEmpty() && !report.incomplete)
    }

    @Test
    fun aCarThatDoesNotAnswerIsUnknownNotHealthy() {
        val report = read(MockObdTransport(VehicleProfiles.IS_300H_2019).apply { unreachableCar = true })
        assertNull(report.lightOn)
        assertNull(report.readiness)
        assertTrue(report.incomplete)
    }
}
