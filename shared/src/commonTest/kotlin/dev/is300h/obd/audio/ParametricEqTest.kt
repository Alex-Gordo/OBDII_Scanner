package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertTrue

class ParametricEqTest {
    @Test
    fun parametricEqPrefersCutsAndCapsCount() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.map {
            when {
                it.centerHz == 100.0 -> it.copy(db = 5.0)
                it.centerHz == 1000.0 -> it.copy(db = -4.0)
                else -> it
            }
        }
        val filters = ParametricEq.propose(measured, target, maxFilters = 10)
        assertTrue(filters.size <= 10)
        val cut = filters.first { it.hz == 100.0 }
        assertTrue(cut.gainDb < 0)
        assertTrue(cut.q > 0.0)
        val boost = filters.firstOrNull { it.gainDb > 0 }
        if (boost != null) assertTrue(boost.gainDb <= 3.0)
        assertTrue(filters.count { it.gainDb < 0 } >= filters.count { it.gainDb > 0 })
        val exported = ParametricEq.exportText(filters)
        assertTrue(exported.contains("100.0"))
        assertTrue(exported.contains("freq_hz gain_db q"))
    }

    @Test
    fun parametricEqNeverExceedsTenFilters() {
        val target = TargetCurve.bands(TargetCurveKind.FLAT)
        val measured = target.mapIndexed { index, band ->
            band.copy(db = if (index % 2 == 0) 4.0 else -4.0)
        }
        val filters = ParametricEq.propose(measured, target, maxFilters = 10)
        assertTrue(filters.size <= 10)
        assertTrue(filters.isNotEmpty())
    }
}
