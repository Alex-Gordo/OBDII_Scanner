package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.selftest.CylinderMisfires
import dev.is300h.obd.selftest.MonitorState
import dev.is300h.obd.selftest.SelfTestReport
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class SelfTestReaderTest {
    private fun read(car: MockObdTransport): SelfTestReport = runBlocking {
        val session = Elm327Session(car, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        SelfTestReader(session).read(VehicleProfiles.IS_300H_2019, nowMs = 5, demo = true).also { session.close() }
    }

    @Test
    fun aHealthyEngineSaysSo() {
        val report = read(MockObdTransport(VehicleProfiles.IS_300H_2019))
        assertEquals("Every finished self-test passed, and no misfires were counted.", report.headline)
        assertEquals((1..4).map { CylinderMisfires(it, 0, 0) }, report.misfires)
        assertEquals(MonitorState.NO_RESULT, report.tests.last().state)
        assertTrue(report.unread.isEmpty(), "${report.unread}")
    }

    @Test
    fun aWornPartAndAMisfireComeFirst() {
        val car = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = listOf(0x0420))
        val report = read(car)
        assertEquals("Outside the car's own limits: Catalytic converter, bank 1. Misfires were counted in cylinder 3.", report.headline)
        assertEquals(MonitorState.FAILED, report.tests.first().state)
        assertEquals(CylinderMisfires(3, 3, 0), report.misfires.single { it.any })
        assertEquals("Misfires were counted in cylinder 3.", report.copy(results = report.results.filter { it.state != MonitorState.FAILED }).headline)
        assertEquals(listOf(0x0420), car.storedCodes, "reading must not clear anything")
    }

    @Test
    fun aSilentCarIsUnknownNotHealthy() {
        val report = read(MockObdTransport(VehicleProfiles.IS_300H_2019).apply { unreachableCar = true })
        assertFalse(report.answered)
        assertEquals("The car did not share its self-test results.", report.headline)
    }

    @Test
    fun missingPartsOfTheAnswerAreNotCalledGood() {
        val full = read(MockObdTransport(VehicleProfiles.IS_300H_2019))
        val noCounts = full.copy(results = full.tests)
        assertEquals("Every finished self-test passed. The car gave no misfire counts.", noCounts.headline)
        assertEquals("The car has no self-test results yet.", full.copy(results = emptyList()).headline)
        val onlyCounts = full.copy(results = full.results - full.tests.toSet())
        assertEquals("No misfires were counted. The other self-tests have no results yet.", onlyCounts.headline)
    }
}
