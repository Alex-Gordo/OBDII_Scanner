package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * How engine speed moves through a gear change. Lexus quotes upshifts down to 0.2 s for the LFA's
 * V10, and the revs fall in only a part of that, while the clutch drags the engine to the next gear.
 */
internal object ShiftMotion {
    /** Spark cut of an upshift. */
    const val UPSHIFT_SEC = 0.13f
    const val DOWNSHIFT_SEC = 0.24f

    private const val DROP_START_SEC = 0.02f
    private const val DROP_END_SEC = 0.09f

    /** When the new gear grips. */
    fun gripSec(upshift: Boolean) = if (upshift) DROP_END_SEC else DOWNSHIFT_SEC * 0.7f

    /** Share of an upshift's drop that is done. A straight line, because a soft curve sounds like gliding. */
    fun dropped(sinceShift: Float) = ((sinceShift - DROP_START_SEC) / (DROP_END_SEC - DROP_START_SEC)).coerceIn(0f, 1f)

    /** The driveline rocks briefly once the new gear grips. After an upshift the revs dip first. */
    fun shake(sinceShift: Float, upshift: Boolean): Float {
        val gripped = sinceShift - gripSec(upshift)
        if (gripped !in 0f..0.5f) return 1f
        val swing = 0.018f * exp(-gripped / 0.12f) * sin(2.0 * PI * 7.0 * gripped).toFloat()
        return if (upshift) 1f - swing else 1f + swing
    }
}
