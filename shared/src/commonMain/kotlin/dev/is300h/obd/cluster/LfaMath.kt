package dev.is300h.obd.cluster

import kotlin.math.pow

/**
 * IS 300h tach styled after the LFA moving-ring cluster.
 * Scale is 0–8 ×1000 r/min with the red zone from 6,000. 0 sits at the bottom
 * and the numerals run clockwise, so 4 is at the top and 8 is lower-right.
 * 0 sits slightly left of straight down so the idle needle clears the odometer.
 */
object LfaMath {
    const val SCALE_MAX = 8
    const val RPM_MAX = 8_000f
    const val REDLINE = 6_000f
    const val EV_RPM = 400f
    /** Compose degrees: 0 is 3 o'clock, clockwise positive. 0 rpm sits at 6 o'clock. */
    const val SWEEP_START_DEG = 90f
    const val SWEEP_DEG = 300f
    const val SLIDE_OUT_MS = 1_200
    const val SLIDE_PEAK_MS = 870
    const val SLIDE_BACK_MS = 800
    const val SLIDE_OVERSHOOT = 1.28f
    const val STARTUP_MS = 5_000
    const val TICK_COUNT = 41

    fun needleDegrees(rpm: Float): Float {
        val t = (rpm / RPM_MAX).coerceIn(0f, 1f)
        return SWEEP_START_DEG + SWEEP_DEG * t
    }

    /**
     * Needle pivot sits below the dial center. Aim from that hub at the scale mark
     * so the pointer still lands on the rpm tick.
     */
    fun needleAimDegrees(rpm: Float, hubOffsetY: Float, targetRadius: Float): Float {
        val rad = kotlin.math.PI / 180.0 * needleDegrees(rpm)
        val tx = kotlin.math.cos(rad).toFloat() * targetRadius
        val ty = kotlin.math.sin(rad).toFloat() * targetRadius
        var deg = (kotlin.math.atan2((ty - hubOffsetY).toDouble(), tx.toDouble()) * 180.0 / kotlin.math.PI).toFloat()
        if (deg < 0f) deg += 360f
        return deg
    }

    /**
     * One step of a slightly under-damped needle spring. Angle only: length stays fixed.
     * zeta ≈ 0.86 and omega ≈ 16 settle a step in about 300 ms.
     */
    fun needleSpring(
        position: Float,
        velocity: Float,
        target: Float,
        dtSec: Float,
        zeta: Float = 0.86f,
        omega: Float = 16f,
    ): Pair<Float, Float> {
        val dt = dtSec.coerceIn(0f, 0.05f)
        val accel = -2f * zeta * omega * velocity - omega * omega * (position - target)
        val nextVel = velocity + accel * dt
        val nextPos = position + nextVel * dt
        return nextPos to nextVel
    }

    fun isEv(rpm: Float?): Boolean = (rpm ?: 0f) < EV_RPM

    /** −1 full charge, 0 eco, +1 full power. */
    fun powerFraction(packKw: Float?): Float = ((packKw ?: 0f) / 40f).coerceIn(-1f, 1f)

    fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }

    fun easeOutCubic(t: Float): Float {
        val x = 1f - t.coerceIn(0f, 1f)
        return 1f - x * x * x
    }

    /**
     * LFA menu slide: slight ease-in, farthest right at 870 ms with ~28% overshoot,
     * then settle by 1200 ms. Values above 1 are the overshoot.
     */
    fun slideOut(elapsedMs: Float): Float {
        if (elapsedMs <= 0f) return 0f
        if (elapsedMs >= SLIDE_OUT_MS) return 1f
        if (elapsedMs <= SLIDE_PEAK_MS) {
            val t = elapsedMs / SLIDE_PEAK_MS
            val eased = t * t * (3f - 2f * t)
            return SLIDE_OVERSHOOT * eased
        }
        val u = (elapsedMs - SLIDE_PEAK_MS) / (SLIDE_OUT_MS - SLIDE_PEAK_MS)
        return SLIDE_OVERSHOOT + (1f - SLIDE_OVERSHOOT) * easeOutCubic(u)
    }

    fun slideBack(elapsedMs: Float): Float {
        val t = (elapsedMs / SLIDE_BACK_MS).coerceIn(0f, 1f)
        return 1f - easeOutCubic(t)
    }

    /** Dots first, then the ring joins, then the needle sweeps to redline and back. */
    fun startupNeedleRpm(progress: Float, settleRpm: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p < 0.58f -> 0f
            p < 0.74f -> REDLINE * easeInOutCubic((p - 0.58f) / 0.16f)
            p < 0.90f -> {
                val u = easeInOutCubic((p - 0.74f) / 0.16f)
                REDLINE + (settleRpm - REDLINE) * u
            }
            else -> settleRpm
        }
    }

    /** 0 before a tick lights, 1 once that glowing dot is fully on. Dots run for about 3 s. */
    fun dotReveal(progress: Float, index: Int, count: Int = TICK_COUNT): Float {
        val p = progress.coerceIn(0f, 1f)
        if (p >= 0.60f) return 1f
        val start = 0.02f + 0.22f * index / (count - 1).coerceAtLeast(1)
        return ((p - start) / 0.04f).coerceIn(0f, 1f)
    }

    fun ringJoin(progress: Float): Float = ((progress.coerceIn(0f, 1f) - 0.56f) / 0.10f).coerceIn(0f, 1f)

    fun sideGaugeReveal(progress: Float): Float = ((progress.coerceIn(0f, 1f) - 0.82f) / 0.16f).coerceIn(0f, 1f)

    fun startupGlow(progress: Float): Float = ringJoin(progress).coerceAtLeast(dotReveal(progress, 0))
}
