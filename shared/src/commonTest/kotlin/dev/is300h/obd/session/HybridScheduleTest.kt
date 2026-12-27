package dev.is300h.obd.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HybridScheduleTest {
    @Test
    fun runsEveryFourthCycleOnTheSameScreen() {
        val schedule = HybridSchedule(everyCycles = 4)
        val runs = List(9) { schedule.due(everyCycle = false, view = "overview") }
        assertEquals(listOf(true, false, false, false, true, false, false, false, true), runs)
    }

    @Test
    fun aScreenChangeRunsItStraightAway() {
        val schedule = HybridSchedule(everyCycles = 4)
        assertTrue(schedule.due(everyCycle = false, view = "dashboard"))
        assertFalse(schedule.due(everyCycle = false, view = "dashboard"))
        assertTrue(schedule.due(everyCycle = false, view = "hybrid"))
        assertFalse(schedule.due(everyCycle = false, view = "hybrid"))
    }

    @Test
    fun aLostSnapshotIsReadAgainStraightAway() {
        val schedule = HybridSchedule(everyCycles = 4)
        schedule.due(everyCycle = false, view = "overview")
        schedule.reset()
        assertTrue(schedule.due(everyCycle = false, view = "overview"))
    }

    @Test
    fun loggingRunsItEveryCycle() {
        val schedule = HybridSchedule(everyCycles = 4)
        assertTrue(List(5) { schedule.due(everyCycle = true, view = "log") }.all { it })
    }
}
