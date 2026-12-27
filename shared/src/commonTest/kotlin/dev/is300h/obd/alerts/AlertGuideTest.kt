package dev.is300h.obd.alerts

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class AlertGuideTest {
    @Test
    fun everyKindIsExplained() {
        for (kind in AlertKind.entries) {
            val advice = AlertGuide.explain(AlertEvent(kind, "", "", 0L))
            assertTrue(advice.meaning.isNotBlank() && advice.action.isNotBlank(), "$kind")
        }
    }

    @Test
    fun knownAndUnknownCodesDiffer() {
        assertContains(DtcGuide.explain("P0420").meaning, "catalytic")
        for (code in listOf("P1234", "C1234", "B1234", "U1234")) {
            assertContains(DtcGuide.explain(code).meaning, "no description")
        }
        assertNotEquals(DtcGuide.explain("C1234").meaning, DtcGuide.explain("B1234").meaning)
    }

    @Test
    fun highVoltageLeakWarnsAboutOrangeCables() {
        assertContains(DtcGuide.explain("P0AA6").action, "orange")
        assertContains(DtcGuide.explain("P0420").action, "never clears")
    }
}
