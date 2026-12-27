package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GearShiftTest {
    @Test
    fun acceleratingShiftsUpOneGearAtATimeAndRpmDrops() {
        val ticks = driveGearbox(14f, pedal = { 0.6f }, speed = { it * 9f })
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
        fun peak(pedal: Float) = driveGearbox(16f, pedal = { pedal }, speed = { it * 7f }).maxOf { it.out.rpm }
        assertTrue(peak(0.9f) > peak(0.2f) * 1.5f)
    }

    @Test
    fun flooringItAtACruiseDropsAGear() {
        val ticks = driveGearbox(8f, pedal = { if (it < 4f) 0.12f else 0.9f }, speed = { 70f + (it - 4f).coerceAtLeast(0f) * 6f })
        val cruise = ticks[390].out
        val kicked = ticks.filter { it.t in 4f..6f }.minOf { it.out.gear }
        assertTrue(kicked < cruise.gear, "cruise gear ${cruise.gear}, after kickdown $kicked")
    }

    @Test
    fun brakingToAStopWorksDownToFirstAndIdles() {
        val ticks = driveGearbox(16f, pedal = { if (it < 6f) 0.5f else 0f }, speed = { if (it < 6f) it * 15f else (90f - (it - 6f) * 12f).coerceAtLeast(0f) })
        assertEquals(1, ticks.last().out.gear)
        assertTrue(abs(ticks.last().out.rpm - 900f) < 40f, "rpm ${ticks.last().out.rpm}")
        assertTrue(shifts(ticks).count { (from, to) -> to < from } >= 3)
        assertEquals(0f, ticks.last().out.load)
    }

    @Test
    fun steadySpeedDoesNotHuntBetweenGears() {
        for (kmh in 10..130 step 5) {
            for (pedal in listOf(0f, 0.1f, 0.3f, 0.6f)) {
                val late = driveGearbox(12f, pedal = { pedal }, speed = { kmh + if ((it * 5).toInt() % 2 == 0) 0f else 1f }).filter { it.t > 6f }
                assertTrue(shifts(late).size <= 1, "hunting at $kmh km/h, pedal $pedal: ${shifts(late)}")
            }
        }
    }
}
