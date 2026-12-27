package dev.is300h.obd.audio

import kotlin.math.max
import kotlin.math.min

/**
 * Smooth road speed from whole km/h readings that arrive a few times a second.
 * Between readings the speed carries on along its recent trend.
 */
internal class SpeedTracker {
    /** Trend in km/h per second. */
    var slope = 0f
        private set
    var speed = 0f
        private set
    private var reading = 0f
    private var changedAt = Double.NaN

    /** Returns true for the first reading, which sets [speed] directly. */
    fun read(timeSec: Double, speedKmh: Float): Boolean {
        val first = changedAt.isNaN()
        if (first) {
            speed = speedKmh
            changedAt = timeSec
        } else if (speedKmh != reading && timeSec > changedAt) {
            // Speed arrives in whole km/h, so the trend is measured between changes.
            val seen = ((speedKmh - reading) / (timeSec - changedAt).toFloat()).coerceIn(-MAX_SLOPE, MAX_SLOPE)
            slope += (seen - slope) * 0.6f
            changedAt = timeSec
        }
        reading = speedKmh
        return first
    }

    fun step(timeSec: Double, dtSec: Float, leadSec: Float) {
        val age = if (changedAt.isNaN()) 0f else (timeSec - changedAt).toFloat().coerceAtLeast(0f)
        if (age > STALE_SEC) slope -= slope * follow(dtSec, 0.2f)
        val ahead = if (reading > 0.5f) slope * (min(age, MAX_CARRY_SEC) + leadSec) else 0f
        speed += (max(0f, reading + ahead) - speed) * follow(dtSec, 0.18f)
    }

    private companion object {
        const val MAX_SLOPE = 30f
        const val MAX_CARRY_SEC = 0.5f
        const val STALE_SEC = 0.9f
    }
}
