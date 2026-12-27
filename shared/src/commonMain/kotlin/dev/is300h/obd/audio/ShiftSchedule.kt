package dev.is300h.obd.audio

import kotlin.math.max
import kotlin.math.pow

/** Gear ratios and shift points of the simulated gearbox. */
internal class ShiftSchedule(private val redline: Float) {

    fun rpmIn(gear: Int, speedKmh: Float) = speedKmh / TOP_SPEED_KMH[gear - 1] * redline

    /** The gear to be in now: [gear] itself or one next to it. */
    fun next(gear: Int, speedKmh: Float, slope: Float, pedal: Float, pedalTarget: Float): Int {
        val up = redline * (0.30f + 0.64f * pedal.pow(1.4f))
        val braking = when {
            slope < -9f -> 0.36f
            slope < -6f -> 0.27f
            else -> 0f
        }
        val down = redline * max(0.15f + 0.42f * pedal.pow(1.2f), braking)
        // Lifting off lowers the shift point. Without the last check that alone would cause an upshift.
        val pressed = pedalTarget > 0.05f && pedalTarget > pedal - 0.1f
        return when {
            gear < TOP_SPEED_KMH.size && pressed && rpmIn(gear, speedKmh) > up -> gear + 1
            gear > 1 && rpmIn(gear - 1, speedKmh) < down -> gear - 1
            else -> gear
        }
    }

    /** A sensible gear when the sound is switched on at speed. */
    fun gearFor(speedKmh: Float): Int {
        var gear = 1
        while (gear < TOP_SPEED_KMH.size && rpmIn(gear, speedKmh) > redline * 0.40f) gear++
        return gear
    }

    private companion object {
        /** Road speed at the redline in each gear. Low enough that town driving uses several gears. */
        val TOP_SPEED_KMH = floatArrayOf(58f, 92f, 132f, 178f, 230f, 290f)
    }
}
