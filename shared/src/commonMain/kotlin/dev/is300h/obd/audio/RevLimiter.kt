package dev.is300h.obd.audio

import kotlin.math.PI
import kotlin.math.sin

/** Spark cut at the redline, about 12 times a second. */
internal class RevLimiter {
    var hits = 0
        private set
    private var phase = 0.0
    private var cutting = false

    /** True while the spark is off. */
    fun cuts(dt: Double, rpm: Float): Boolean {
        if (rpm < EngineSoundPolicy.REDLINE - 40f) {
            cutting = false
            return false
        }
        phase += dt * 12.0
        val cut = sin(phase * 2.0 * PI) > 0.15
        if (cut && !cutting) hits++
        cutting = cut
        return cut
    }
}
