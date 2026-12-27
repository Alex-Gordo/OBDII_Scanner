package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VirtualGearboxTest {
    @Test
    fun rpmStaysSmoothBetweenSlowReadings() {
        val ticks = driveGearbox(10f, every = 1.2f, pedal = { 0.5f }, speed = { it * 10f })
        val jump = ticks.zipWithNext().maxOf { (a, b) -> abs(b.out.rpm - a.out.rpm) }
        assertTrue(jump < 600f, "largest change in 10 ms was $jump")
        assertTrue(ticks.all { it.out.rpm in 800f..8_700f })
    }

    @Test
    fun parkedCarRevsWithThePedal() {
        val ticks = driveGearbox(4f, pedal = { if (it < 2f) 0f else 0.8f }, speed = { 0f })
        assertTrue(abs(ticks[150].out.rpm - 900f) < 40f)
        assertTrue(ticks.last().out.rpm > 3_000f)
        assertTrue(shifts(ticks).isEmpty())
    }

    @Test
    fun pedalIsEstimatedWhenTheCarDoesNotReportIt() {
        val ticks = driveGearbox(14f, pedal = { null }, speed = { if (it < 8f) it * 10f else (80f - (it - 8f) * 12f).coerceAtLeast(0f) })
        val pulling = ticks.first { it.t >= 6f }.out
        val slowing = ticks.first { it.t >= 11f }.out
        assertTrue(pulling.load > 0.4f, "load ${pulling.load}")
        assertEquals(0f, slowing.load)
        assertTrue(shifts(ticks).any { (from, to) -> to > from })
    }

    @Test
    fun startingAtSpeedPicksASensibleGear() {
        val first = driveGearbox(1f, pedal = { 0.15f }, speed = { 100f }).first().out
        assertTrue(first.gear >= 4 && first.rpm < 5_000f, "gear ${first.gear} rpm ${first.rpm}")
    }

    @Test
    fun demoRunUsesFourGearsAndEndsAtIdle() {
        val ticks = driveGearbox(EngineDemoRun.SECONDS, every = 0.016f, pedal = EngineDemoRun::pedal, speed = EngineDemoRun::speedKmh)
        assertEquals(4, ticks.maxOf { it.out.gear })
        assertEquals(1, ticks.last().out.gear)
        assertTrue(ticks.last().out.rpm < 1_100f)
    }
}
