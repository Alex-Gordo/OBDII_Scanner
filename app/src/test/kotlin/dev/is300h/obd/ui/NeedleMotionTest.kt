package dev.is300h.obd.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import dev.is300h.obd.audio.Rev
import dev.is300h.obd.lfa.Needle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The needle on a hand-cranked frame clock. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class NeedleMotionTest {
    @get:Rule
    val compose = createComposeRule()

    private var gears by mutableStateOf(true)
    private var rev: Rev? = Rev(7_000f, 2)
    private lateinit var needle: Needle

    private fun start() {
        compose.mainClock.autoAdvance = false
        compose.setContent { needle = rememberNeedle(1_500f, if (gears) ({ rev }) else null) }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun aGearChangeSnapsTheNeedleAndItsLight() {
        start()
        assertEquals(7_000f, needle.rpm, 5f)
        rev = Rev(4_900f, 3)
        compose.mainClock.advanceTimeBy(100)
        assertEquals(4_900f, needle.rpm, 60f)
        assertEquals(3, needle.gear)
        compose.mainClock.advanceTimeBy(200)
        assertTrue("light still at ${needle.trail}", needle.trail < 5_100f)
    }

    @Test
    fun theNeedleReturnsToTheRealEngineWhenTheGearsStop() {
        start()
        rev = null
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("a silent gearbox", 1_500f, needle.rpm, 5f)
        assertEquals(0, needle.gear)
        rev = Rev(6_000f, 4)
        compose.mainClock.advanceTimeBy(500)
        assertEquals(4, needle.gear)
        gears = false
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("gears switched off", 1_500f, needle.rpm, 5f)
        assertEquals(0, needle.gear)
    }
}
