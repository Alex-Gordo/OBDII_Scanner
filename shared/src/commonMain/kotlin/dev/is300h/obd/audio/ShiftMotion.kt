package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * How engine speed moves through a gear change, after a recording of an LFA. The sound falls away
 * while the clutch is open and the revs hang, then the next gear grips and pulls them down in a
 * tenth of a second with a bark. The recorded car holds the gap for about 0.4 s. Lexus quotes
 * upshifts down to 0.2 s, and this is that quickest one.
 */
internal object ShiftMotion {
    /** Spark cut of an upshift. The new gear grips when it ends. */
    const val CUT_SEC = 0.10f
    const val UPSHIFT_SEC = 0.20f
    const val DOWNSHIFT_SEC = 0.24f

    /** Share of the revs lost while the clutch is open. */
    private const val HANG_LOSS = 0.05f

    /** When the new gear grips. */
    fun gripSec(upshift: Boolean) = if (upshift) CUT_SEC else DOWNSHIFT_SEC * 0.7f

    /** RPM during an upshift that began at [from]. Straight lines, because a soft curve sounds like gliding. */
    fun upshiftRpm(sinceShift: Float, from: Float, target: Float): Float {
        val hanging = from * (1f - HANG_LOSS * (sinceShift / CUT_SEC).coerceAtMost(1f))
        val pulled = ((sinceShift - CUT_SEC) / (UPSHIFT_SEC - CUT_SEC)).coerceIn(0f, 1f)
        return hanging + (target - hanging) * pulled
    }

    /** The driveline rocks briefly in the new gear. After an upshift the revs dip first. */
    fun shake(sinceShift: Float, upshift: Boolean): Float {
        val settled = sinceShift - if (upshift) UPSHIFT_SEC else gripSec(false)
        if (settled !in 0f..0.5f) return 1f
        val swing = exp(-settled / 0.12f) * sin(2.0 * PI * 7.0 * settled).toFloat()
        return if (upshift) 1f - 0.04f * swing else 1f + 0.018f * swing
    }
}
