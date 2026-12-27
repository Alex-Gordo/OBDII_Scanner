package dev.is300h.obd.audio

/**
 * Turns the raw accelerator pedal sensor (PID 0149) into 0..1.
 * The sensor does not rest at zero and does not reach 100 %, and both ends
 * differ between cars, so the resting point is learned from the lowest reading.
 */
class PedalScale {
    private var rest = MAX_REST

    fun fraction(rawPct: Float): Float {
        if (rawPct < rest) rest = rawPct.coerceAtLeast(0f)
        return ((rawPct - rest - DEAD_ZONE) / SPAN).coerceIn(0f, 1f)
    }

    fun reset() {
        rest = MAX_REST
    }

    private companion object {
        /** A higher first reading means the pedal is already pressed. */
        const val MAX_REST = 20f
        const val DEAD_ZONE = 1f
        const val SPAN = 55f
    }
}
