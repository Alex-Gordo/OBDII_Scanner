package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HeadUnitAdvisorTest {
    @Test
    fun advisorCutsBassWhenCabinIsBoomy() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.map {
            if (it.centerHz in 63.0..160.0) it.copy(db = 4.5) else it
        }
        val advice = HeadUnitAdvisor.tone(measured, target)
        assertTrue(advice.bass < 0)
        assertEquals(0, advice.mid)
        assertTrue(advice.summary().contains("Bass"))
    }

    @Test
    fun balancePrefersQuieterSide() {
        val advice = HeadUnitAdvisor.balance(leftDb = -16.0, rightDb = -20.0, frontDb = -18.0, rearDb = -18.0)
        assertTrue(advice.balance > 0)
        assertEquals(0, advice.fader)
    }
}
