package dev.is300h.obd.cluster

import kotlin.math.exp
import kotlin.math.pow

/**
 * IS 300h tach styled after the LFA moving-ring cluster.
 * Scale is 0–8 ×1000 r/min with the red zone from 6,000. The numerals run clockwise
 * and the gap sits at the bottom: 0 is lower-left, 4 is at the top, 8 is lower-right.
 */
object LfaMath {
    const val SCALE_MAX = 8
    const val RPM_MAX = 8_000f
    const val REDLINE = 6_000f
    const val EV_RPM = 400f
    /** Compose degrees: 0 is 3 o'clock, clockwise positive. 0 rpm sits at 7 o'clock. */
    const val SWEEP_START_DEG = 120f
    const val SWEEP_DEG = 300f

    fun needleDegrees(rpm: Float): Float {
        val t = (rpm / RPM_MAX).coerceIn(0f, 1f)
        return SWEEP_START_DEG + SWEEP_DEG * t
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

    /** One step of a needle that follows simulated revs. These are smooth already, so it only rounds off single frames. */
    fun needleSnap(position: Float, target: Float, dtSec: Float): Float =
        position + (target - position) * (1f - exp(-dtSec.coerceIn(0f, 0.05f) / 0.012f))

    fun isEv(rpm: Float?): Boolean = (rpm ?: 0f) < EV_RPM

    /** −1 full charge, 0 eco, +1 full power. */
    fun powerFraction(packKw: Float?): Float = ((packKw ?: 0f) / 40f).coerceIn(-1f, 1f)

    fun easeInOutCubic(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return if (x < 0.5f) 4f * x * x * x else 1f - (-2f * x + 2f).pow(3) / 2f
    }
}
