package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PedalScaleTest {
    @Test
    fun pedalScaleLearnsTheRestingPoint() {
        val scale = PedalScale()
        assertEquals(0f, scale.fraction(16f))
        assertEquals(0f, scale.fraction(16.5f))
        assertTrue(scale.fraction(45f) in 0.4f..0.6f)
        assertEquals(1f, scale.fraction(80f))
        // Connected with the pedal already pressed: still reads as pressed.
        assertTrue(PedalScale().fraction(50f) > 0.4f)
    }
}
