package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VirtualGearboxTest {
    private class Tick(val t: Float, val out: VirtualGearbox.Output)

    /** Readings every [every] seconds in whole km/h, like the car sends them. */
    private fun run(
        seconds: Float,
        every: Float = 0.2f,
        pedal: (Float) -> Float?,
        speed: (Float) -> Float,
    ): List<Tick> {
        val box = VirtualGearbox(redline = 8_700f, idle = 900f)
        val ticks = ArrayList<Tick>()
        var next = 0f
        for (i in 0 until (seconds * 100).toInt()) {
            val t = i / 100f
            if (t >= next) {
                box.drive(t.toDouble(), floor(speed(t)), pedal(t), 0f)
                next += every
            }
            ticks += Tick(t, box.step(t.toDouble(), 0.01f))
        }
        return ticks
    }

    private fun shifts(ticks: List<Tick>) = ticks.zipWithNext()
        .filter { (a, b) -> a.out.gear != b.out.gear }
        .map { (a, b) -> a.out.gear to b.out.gear }

    @Test
    fun acceleratingShiftsUpOneGearAtATimeAndRpmDrops() {
        val ticks = run(14f, pedal = { 0.6f }, speed = { it * 9f })
        val shifts = shifts(ticks)
        assertTrue(shifts.size >= 3, "expected several upshifts, got $shifts")
        assertTrue(shifts.all { (from, to) -> to == from + 1 }, "$shifts")
        val at = ticks.indexOfFirst { it.out.gear == 2 }
        val before = ticks[at - 10].out.rpm
        val after = ticks[at + 30].out.rpm
        assertTrue(after < before * 0.8f, "an upshift should drop the revs, $before -> $after")
        assertTrue(ticks.any { it.out.sparkCut })
        assertEquals(shifts.size, ticks.count { it.out.gearIn })
    }

    @Test
    fun morePedalHoldsAGearLonger() {
        fun peak(pedal: Float) = run(16f, pedal = { pedal }, speed = { it * 7f }).maxOf { it.out.rpm }
        assertTrue(peak(0.9f) > peak(0.2f) * 1.5f)
    }

    @Test
    fun flooringItAtACruiseDropsAGear() {
        val ticks = run(8f, pedal = { if (it < 4f) 0.12f else 0.9f }, speed = { 70f + (it - 4f).coerceAtLeast(0f) * 6f })
        val cruise = ticks[390].out
        val kicked = ticks.filter { it.t in 4f..6f }.minOf { it.out.gear }
        assertTrue(kicked < cruise.gear, "cruise gear ${cruise.gear}, after kickdown $kicked")
    }

    @Test
    fun brakingToAStopWorksDownToFirstAndIdles() {
        val ticks = run(16f, pedal = { if (it < 6f) 0.5f else 0f }, speed = { if (it < 6f) it * 15f else (90f - (it - 6f) * 12f).coerceAtLeast(0f) })
        assertEquals(1, ticks.last().out.gear)
        assertTrue(abs(ticks.last().out.rpm - 900f) < 40f, "rpm ${ticks.last().out.rpm}")
        assertTrue(shifts(ticks).count { (from, to) -> to < from } >= 3)
        assertEquals(0f, ticks.last().out.load)
    }

    @Test
    fun steadySpeedDoesNotHuntBetweenGears() {
        for (kmh in 10..130 step 5) {
            for (pedal in listOf(0f, 0.1f, 0.3f, 0.6f)) {
                val late = run(12f, pedal = { pedal }, speed = { kmh + if ((it * 5).toInt() % 2 == 0) 0f else 1f }).filter { it.t > 6f }
                assertTrue(shifts(late).size <= 1, "hunting at $kmh km/h, pedal $pedal: ${shifts(late)}")
            }
        }
    }

    @Test
    fun rpmStaysSmoothBetweenSlowReadings() {
        val ticks = run(10f, every = 1.2f, pedal = { 0.5f }, speed = { it * 10f })
        val jump = ticks.zipWithNext().maxOf { (a, b) -> abs(b.out.rpm - a.out.rpm) }
        assertTrue(jump < 600f, "largest change in 10 ms was $jump")
        assertTrue(ticks.all { it.out.rpm in 800f..8_700f })
    }

    @Test
    fun parkedCarRevsWithThePedal() {
        val ticks = run(4f, pedal = { if (it < 2f) 0f else 0.8f }, speed = { 0f })
        assertTrue(abs(ticks[150].out.rpm - 900f) < 40f)
        assertTrue(ticks.last().out.rpm > 3_000f)
        assertTrue(shifts(ticks).isEmpty())
    }

    @Test
    fun pedalIsEstimatedWhenTheCarDoesNotReportIt() {
        val ticks = run(14f, pedal = { null }, speed = { if (it < 8f) it * 10f else (80f - (it - 8f) * 12f).coerceAtLeast(0f) })
        val pulling = ticks.first { it.t >= 6f }.out
        val slowing = ticks.first { it.t >= 11f }.out
        assertTrue(pulling.load > 0.4f, "load ${pulling.load}")
        assertEquals(0f, slowing.load)
        assertTrue(shifts(ticks).any { (from, to) -> to > from })
    }

    @Test
    fun startingAtSpeedPicksASensibleGear() {
        val first = run(1f, pedal = { 0.15f }, speed = { 100f }).first().out
        assertTrue(first.gear >= 4 && first.rpm < 5_000f, "gear ${first.gear} rpm ${first.rpm}")
    }

    @Test
    fun demoRunUsesFourGearsAndEndsAtIdle() {
        val ticks = run(EngineDemoRun.SECONDS, every = 0.016f, pedal = EngineDemoRun::pedal, speed = EngineDemoRun::speedKmh)
        assertEquals(4, ticks.maxOf { it.out.gear })
        assertEquals(1, ticks.last().out.gear)
        assertTrue(ticks.last().out.rpm < 1_100f)
    }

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
