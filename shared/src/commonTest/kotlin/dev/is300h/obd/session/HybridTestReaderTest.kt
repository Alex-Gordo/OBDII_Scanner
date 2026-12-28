package dev.is300h.obd.session

import dev.is300h.obd.hybridtest.HYBRID_PROBES
import dev.is300h.obd.hybridtest.HybridTestStop
import dev.is300h.obd.hybridtest.ProbeOutcome
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class HybridTestReaderTest {
    @Test
    fun aParkedCarIsAskedEverythingOnce() = runTest {
        val (transport, session) = connectTimed(VehicleProfiles.ES_300H_2019)
        transport.car.car.standing = true
        transport.sent.clear()
        val progress = mutableListOf<Int>()
        val report = HybridTestReader(session).read("ES", nowMs = 5, demo = false) { done, _ -> progress += done }
        assertNull(report.stop)
        assertEquals(HYBRID_PROBES, report.results.map { it.probe })
        assertEquals(HYBRID_PROBES.size, progress.last())
        val sent = transport.sent.map { it.second }
        assertEquals(HYBRID_PROBES.map { it.request }, sent.filter { !it.startsWith("AT") && it != "010D" })
        assertTrue(sent.lastIndexOf("ATSH7DF") > sent.indexOfLast { it.startsWith("22") }, "the address is put back")
        val outcome = report.results.associate { (it.probe.unit.requestId + it.probe.request) to it.outcome }
        assertEquals(ProbeOutcome.ANSWERED, outcome["7E2015B"])
        assertEquals(ProbeOutcome.ANSWERED, outcome["7E22181"], "a long reply")
        assertEquals(ProbeOutcome.ANSWERED, outcome["747221814"])
        assertEquals(ProbeOutcome.SILENT, outcome["7E22141"])
        val text = report.toText("today")
        assertTrue("7E2" in text && "2181 Battery block voltages: Answered: " in text && "CC BY-SA 4.0" in text, text)
        assertTrue("DEMO" !in text && "Not asked" !in text)
    }

    @Test
    fun aMovingCarIsNotAsked() = runTest {
        val (transport, session) = connectTimed()
        transport.sent.clear()
        val report = HybridTestReader(session).read("IS", nowMs = 5, demo = false)
        assertEquals(HybridTestStop.MOVING, report.stop)
        assertEquals(listOf("010D"), transport.sent.map { it.second }.filter { !it.startsWith("AT") })
        assertEquals("No hybrid reading was asked.", report.headline)
    }

    @Test
    fun itStopsWhenTheCarStartsToMove() = runTest {
        val (transport, session) = connectTimed()
        transport.car.car.standing = true
        val report = HybridTestReader(session).read("IS", nowMs = 5, demo = false) { done, _ ->
            if (done >= 8) transport.car.car.standing = false
        }
        assertEquals(HybridTestStop.MOVING, report.stop)
        assertEquals(8, report.results.size)
        assertTrue("Not asked: ${HYBRID_PROBES.size - 8} of" in report.toText("today"))
    }

    @Test
    fun anUnknownSpeedIsNotParked() = runTest {
        val (transport, session) = connectTimed()
        transport.car.car.standing = true
        transport.car.silentPids = setOf(0x0D)
        assertEquals(HybridTestStop.NO_SPEED, HybridTestReader(session).read("IS", nowMs = 5, demo = false).stop)
    }

    @Test
    fun aStalledAdapterEndsTheTest() = runTest {
        val (transport, session) = connectTimed()
        transport.car.car.standing = true
        val report = HybridTestReader(session).read("IS", nowMs = 5, demo = false) { done, _ -> if (done >= 4) transport.silent = true }
        assertEquals(HybridTestStop.ADAPTER, report.stop)
        assertEquals(4, report.results.size)
    }
}
