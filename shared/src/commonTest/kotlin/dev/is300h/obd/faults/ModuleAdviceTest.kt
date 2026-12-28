package dev.is300h.obd.faults

import dev.is300h.obd.session.ModuleReader
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Brake and airbag codes come with what to do, not only with what they mean. */
class ModuleAdviceTest {
    private val stop = "Do not drive until a workshop has checked the brakes."

    private fun text(module: ModuleCodes) = FaultReport(0L, "IS 300h", false, emptyList(), modules = listOf(module)).toText("now")

    @Test
    fun weakBrakesInTheReportSayDoNotDrive() {
        val brakes = ModuleReader.decode(CarModule.BRAKES, "7B80453015256\r\r>")
        assertEquals(listOf("C1256"), brakes.codes)
        assertContains(text(brakes), stop)
        assertEquals(listOf(true, true), brakes.notes().map { it.urgent })
    }

    @Test
    fun theSameAdviceIsGivenOnce() {
        val brakes = ModuleCodes(CarModule.BRAKES, listOf("C1252", "C1253", "C1256"))
        assertEquals(1, text(brakes).split(stop).size - 1)
        val sensors = ModuleCodes(CarModule.BRAKES, listOf("C0200", "C0205"))
        assertEquals(3, sensors.notes().size)
        assertFalse(sensors.notes().any { it.urgent })
    }

    @Test
    fun onlyTheUrgentCodeStandsOutAndItsAdviceStandsAlone() {
        val notes = ModuleCodes(CarModule.BRAKES, listOf("C0200", "C1256")).notes()
        assertEquals(listOf(false, true, true), notes.map { it.urgent })
        assertContains(notes.last().text, stop)
    }
}
