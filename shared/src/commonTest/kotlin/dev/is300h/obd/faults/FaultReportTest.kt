package dev.is300h.obd.faults

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.DtcDecoder.Kind
import dev.is300h.obd.pid.ReadinessDecoder
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class FaultReportTest {
    private fun faults(vararg codes: Pair<String, Kind>) = faultsFrom(codes.map { DtcDecoder.Dtc(it.first, it.second, "test") })
    private fun report(light: Boolean?, faults: List<Fault> = emptyList()) = FaultReport(0L, "IS 300h", light, faults)

    @Test
    fun aCodeOnSeveralListsIsOneFaultWithTheSurestStatus() {
        val found = faults("P0171" to Kind.PENDING, "P0420" to Kind.PERMANENT, "P0420" to Kind.PENDING, "P0420" to Kind.STORED)
        assertEquals(listOf(Fault("P0420", FaultStatus.CONFIRMED), Fault("P0171", FaultStatus.SUSPECTED)), found)
    }

    @Test
    fun theHeadlineNamesTheConfirmedCode() {
        val found = faults("P0171" to Kind.PENDING, "P0420" to Kind.STORED)
        assertEquals("The engine light is on. The car reports P0420.", report(true, found).headline)
        assertContains(report(false, faults("P0171" to Kind.PENDING)).headline, "off, but the car remembers P0171")
    }

    @Test
    fun aSilentCarIsNeverCalledHealthy() {
        assertContains(report(null).headline, "did not say")
        assertContains(report(true).headline, "gave no code")
        assertContains(report(null).copy(incomplete = true).toText("now"), FaultReport.INCOMPLETE)
        assertNull(report(null).unfinishedTests)
    }

    @Test
    fun kilometresWithTheLightOnNeedALight() {
        val driven = report(false).copy(kmWithLight = 0, kmSinceClear = 1234, warmUpsSinceClear = 41)
        assertEquals(listOf("1234 km", "41"), driven.history().map { it.second })
        assertEquals(3, driven.copy(lightOn = true).history().size)
    }

    @Test
    fun theHybridEcuCanSwitchTheLightOn() {
        assertEquals(true, ReadinessDecoder.lightOn("7E806410100070000\r7EA06410181000000\r\r>"))
        assertEquals(false, ReadinessDecoder.lightOn("7E806410100070000\r\r>"))
        assertNull(ReadinessDecoder.lightOn("NO DATA\r\r>"))
    }

    @Test
    fun theSharedTextExplainsTheCode() {
        val text = report(true, faults("P0420" to Kind.STORED)).toText("28 Dec")
        assertContains(text, "catalytic")
        assertContains(text, "Note the code and have it read by a workshop.")
        assertFalse(text.contains("DEMO"))
    }
}
