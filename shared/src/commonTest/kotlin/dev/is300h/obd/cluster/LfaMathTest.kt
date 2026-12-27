package dev.is300h.obd.cluster

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LfaMathTest {
    @Test
    fun scaleIsSymmetricAroundTheTop() {
        assertEquals(120f, LfaMath.needleDegrees(0f), 0.01f)
        assertEquals(270f, LfaMath.needleDegrees(4_000f), 0.01f)
        assertEquals(60f, LfaMath.needleDegrees(8_000f) - 360f, 0.01f)
    }

    @Test
    fun needleSpringSettlesWithoutChangingDirectionForever() {
        var pos = 0f
        var vel = 0f
        repeat(40) {
            val next = LfaMath.needleSpring(pos, vel, 3_000f, 1f / 60f)
            pos = next.first
            vel = next.second
        }
        assertTrue(pos in 2_850f..3_150f, "needle should settle near the target, was $pos")
    }

    @Test
    fun evBelowThreshold() {
        assertTrue(LfaMath.isEv(0f))
        assertTrue(LfaMath.isEv(399f))
        assertFalse(LfaMath.isEv(400f))
    }

    @Test
    fun powerMeterClamps() {
        assertEquals(-1f, LfaMath.powerFraction(-80f))
        assertEquals(0f, LfaMath.powerFraction(0f))
        assertEquals(1f, LfaMath.powerFraction(90f))
    }
}
