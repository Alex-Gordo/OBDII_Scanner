package dev.is300h.obd.audio

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EngineSoundPolicyTest {
    @Test
    fun parkedOnlyMutesWhileMovingUnlessTheDriverOptsIn() {
        assertFalse(EngineSoundPolicy.shouldPlay(false, 0f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 0f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertFalse(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = false, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = true, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(false, 0f, parkedOnly = true, allowDriving = false, demoRev = true))
        assertFalse(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = false, demoRev = true))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = false, allowDriving = true, demoRev = false))
        assertTrue(EngineSoundPolicy.shouldPlay(true, 24f, parkedOnly = true, allowDriving = true, demoRev = true))
    }

    @Test
    fun parkedOnlyStaysMutedWhenTheSpeedIsUnknown() {
        assertFalse(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = true, allowDriving = false, demoRev = false))
        assertFalse(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = true, allowDriving = false, demoRev = true))
        assertTrue(EngineSoundPolicy.shouldPlay(true, null, parkedOnly = false, allowDriving = true, demoRev = false))
    }

    @Test
    fun loadPrefersThrottleThenEngineLoad() {
        assertEquals(0.4f, EngineSoundPolicy.load(40f, 80f, 20f))
        assertEquals(0.8f, EngineSoundPolicy.load(null, 80f, 20f))
        assertEquals(0.5f, EngineSoundPolicy.load(null, null, 20f))
        assertEquals(0f, EngineSoundPolicy.load(null, null, -20f), "regeneration is not engine load")
    }
}
