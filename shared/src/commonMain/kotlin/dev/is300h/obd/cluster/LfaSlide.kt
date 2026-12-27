package dev.is300h.obd.cluster

/** Spring that carries the dial aside when a menu opens. */
object LfaSlide {
    const val PEAK_MS = 870
    const val BACK_MS = 1_200
    /** Underdamped menu spring. First peak lands at PEAK_MS. */
    const val ZETA = 0.40f

    /**
     * Underdamped menu slide from 0 to 1. Damping 0.40 puts the first peak at
     * 870 ms with about 25% overshoot. After the peak the same spring returns
     * with a higher stiffness so the bounce settles by 1200 ms.
     */
    fun out(elapsedMs: Float): Float {
        if (elapsedMs <= 0f) return 0f
        val t = elapsedMs / 1000f
        val peakT = PEAK_MS / 1000f
        if (t <= peakT) return riseStep(t)
        val peak = riseStep(peakT)
        return returnStep(t - peakT, peak)
    }

    fun back(elapsedMs: Float): Float = 1f - out(elapsedMs)

    /** Time until the spring stays within 2% of the target. */
    fun settledMs(): Int = BACK_MS

    private fun riseStep(tSec: Float): Float {
        val zeta = ZETA
        val omegaD = (kotlin.math.PI / (PEAK_MS / 1000.0)).toFloat()
        val omega = omegaD / kotlin.math.sqrt(1f - zeta * zeta)
        val decay = kotlin.math.exp(-zeta * omega * tSec)
        val mix = zeta / kotlin.math.sqrt(1f - zeta * zeta)
        return 1f - decay * (kotlin.math.cos(omegaD * tSec) + mix * kotlin.math.sin(omegaD * tSec))
    }

    /** Free response from rest at [peak] back toward 1, stiff enough to settle by 1.2 s. */
    private fun returnStep(tSec: Float, peak: Float): Float {
        val zeta = 0.42f
        val omega = 18f
        val omegaD = omega * kotlin.math.sqrt(1f - zeta * zeta)
        val mix = zeta / kotlin.math.sqrt(1f - zeta * zeta)
        val decay = kotlin.math.exp(-zeta * omega * tSec)
        val value = 1f + (peak - 1f) * decay * (kotlin.math.cos(omegaD * tSec) + mix * kotlin.math.sin(omegaD * tSec))
        return if (tSec >= (BACK_MS - PEAK_MS) / 1000f) 1f else value
    }
}
