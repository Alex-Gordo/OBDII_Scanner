package dev.is300h.obd.audio

import kotlin.math.floor

internal class Tick(val t: Float, val out: VirtualGearbox.Output)

/** Readings every [every] seconds in whole km/h, like the car sends them. */
internal fun driveGearbox(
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

internal fun shifts(ticks: List<Tick>) = ticks.zipWithNext()
    .filter { (a, b) -> a.out.gear != b.out.gear }
    .map { (a, b) -> a.out.gear to b.out.gear }
