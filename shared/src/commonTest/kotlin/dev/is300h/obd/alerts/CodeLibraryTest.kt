package dev.is300h.obd.alerts

import dev.is300h.obd.faults.Fault
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.FaultStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class CodeLibraryTest {
    private val asked = mutableListOf<String>()
    private val files = mapOf(
        "P0A" to "Credit\n#P0A7A\nT Generator Inverter Performance\nD Long text.\nL Rare\nH Common\nS Lamp on\n" +
            "#P0A80\nT Replace Battery\nD Last one.\n",
        "C02" to "Credit\n#C0200\nT ABS Solenoid Valve Front Left Circuit\nD Other meaning.\n#C0246\nT ABS Performance\nD No.\n",
        "B01" to "Credit\n#B0116\nT Camera Washer Actuator N\nD Airbag at Toyota.\n",
    )

    @BeforeTest
    fun install() {
        CodeLibrary.source = { name -> asked += name; files[name] }
    }

    @AfterTest
    fun remove() {
        CodeLibrary.source = { null }
    }

    @Test
    fun readsOneEntryWithTheLikeliestCauseFirst() {
        val details = CodeLibrary.find("P0A7A")!!
        assertEquals("Generator Inverter Performance", details.title)
        assertEquals("Long text.", details.description)
        assertEquals(listOf("Common", "Rare"), details.causes.map { it.text })
        assertEquals(listOf("Lamp on"), details.symptoms)
        assertEquals("Last one.", CodeLibrary.find("P0A80")?.description)
        assertEquals(listOf("P0A"), asked, "The file is read once")
    }

    @Test
    fun missingOrOddCodesHaveNoDetails() {
        for (code in listOf(null, "", "P0A7B", "P1604", "p0a80", "../x", "P0A80\n")) assertNull(CodeLibrary.find(code), "$code")
        assertFalse("../" in asked)
    }

    @Test
    fun ownWordsWinAndTheStandardNameFillsTheGaps() {
        assertContains(DtcGuide.explain("P0A80").meaning, "needs replacing")
        assertEquals("Standard name: Generator Inverter Performance.", DtcGuide.explain("P0A7A").meaning)
        assertContains(DtcGuide.explain("P0A7B").meaning, "no description")
    }

    @Test
    fun chassisAndBodyCodesNeverGetAStandardName() {
        for (code in listOf("C0200", "C0246", "B0116")) assertNull(CodeLibrary.find(code), code)
        assertContains(DtcGuide.explain("C0246").meaning, "brakes or steering")
        assertContains(DtcGuide.explain("B0116").meaning, "airbags or comfort")
        assertContains(DtcGuide.explain("C0200").meaning, "speed sensor")
    }

    @Test
    fun theSharedReportNamesTheCauses() {
        fun report(code: String) = FaultReport(0L, "Car", true, listOf(Fault(code, FaultStatus.CONFIRMED))).toText("now")
        assertContains(report("P0A7A"), "Likely causes, for all makes: Common; Rare")
        assertFalse("Likely causes" in report("P0A80"))
    }
}
