package dev.is300h.obd.faults

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

/** The headline never speaks for a unit that has codes, may have codes, or did not say. */
class ModuleHeadlineTest {
    private val engineCode = listOf(Fault("P0420", FaultStatus.CONFIRMED))
    private val lightOff = "The engine light is off, and the engine reported no codes."
    private val lightOn = "The engine light is on. The car reports P0420."

    private fun off(vararg modules: ModuleCodes) = FaultReport(0L, "IS 300h", false, emptyList(), modules = modules.toList()).headline
    private fun on(vararg modules: ModuleCodes) = FaultReport(0L, "IS 300h", true, engineCode, modules = modules.toList()).headline

    private fun brakes(vararg codes: String) = ModuleCodes(CarModule.BRAKES, codes.toList())
    private val silentAirbags = ModuleCodes(CarModule.AIRBAGS, null)

    @Test
    fun codesOfAUnitAreNamedWhateverTheLightSays() {
        assertEquals("$lightOff The brakes report C0200, C1241.", off(brakes("C0200", "C1241"), silentAirbags))
        assertEquals("$lightOn The brakes report C0200.", on(brakes("C0200"), silentAirbags))
        val airbags = ModuleCodes(CarModule.AIRBAGS, listOf("B0100"))
        assertEquals("$lightOff The brakes report C0200. The airbags report B0100.", off(brakes("C0200"), airbags))
    }

    @Test
    fun anUnclearAnswerMayHideCodes() {
        val unclear = ModuleCodes(CarModule.AIRBAGS, null, unclear = "53 02 42")
        assertEquals("$lightOff The airbags may have codes, but their answer was unclear.", off(brakes(), unclear))
        assertEquals("$lightOn The airbags may have codes, but their answer was unclear.", on(brakes(), unclear))
    }

    @Test
    fun silentOrUnaskedUnitsLeaveOnlyTheEnginesWord() {
        val silent = arrayOf(ModuleCodes(CarModule.BRAKES, null), silentAirbags)
        for (headline in listOf(off(*silent), off(), off(brakes(), silentAirbags))) assertEquals(lightOff, headline)
        for (headline in listOf(on(*silent), on())) assertEquals(lightOn, headline)
        val noCode = FaultReport(0L, "IS 300h", true, emptyList(), modules = silent.toList())
        assertContains(noCode.headline, "the engine gave no code")
    }

    @Test
    fun anUnknownLightStillNamesTheBrakes() {
        val report = FaultReport(0L, "IS 300h", null, emptyList(), modules = listOf(brakes("C0200")))
        assertContains(report.headline, "The brakes report C0200.")
        assertContains(report.toText("now"), report.headline)
    }

    @Test
    fun anUnreadCodeListIsNotNoCodes() {
        val report = FaultReport(0L, "IS 300h", false, emptyList(), incomplete = true)
        assertEquals("The engine light is off, but not every code list could be read.", report.headline)
    }
}
