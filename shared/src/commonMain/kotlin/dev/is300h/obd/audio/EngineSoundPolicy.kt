package dev.is300h.obd.audio

/**
 * When the cabin engine sound may play, and how hard the engine is working.
 * Defaults stay silent: sound off, and muted whenever the car is moving.
 */
object EngineSoundPolicy {
    const val EV_RPM = 400f
    const val REDLINE = 6_000f

    /** Negative pack power is regeneration, which is not load on the engine. */
    fun load(throttlePct: Float?, engineLoadPct: Float?, powerKw: Float?): Float {
        throttlePct?.let { return (it / 100f).coerceIn(0f, 1f) }
        engineLoadPct?.let { return (it / 100f).coerceIn(0f, 1f) }
        return ((powerKw ?: 0f) / 40f).coerceIn(0f, 1f)
    }

    /** A null [speedKmh] means the car is connected but its speed is unknown: treat it as moving. */
    fun shouldPlay(
        enabled: Boolean,
        speedKmh: Float?,
        parkedOnly: Boolean,
        allowDriving: Boolean,
        demoRev: Boolean,
    ): Boolean {
        if (!enabled && !demoRev) return false
        if (mutedWhileMoving(parkedOnly, allowDriving) && (speedKmh == null || speedKmh > 0.5f)) return false
        return true
    }

    fun mutedWhileMoving(parkedOnly: Boolean, allowDriving: Boolean): Boolean {
        // Parked only and Play while driving stay inverses. Mute while moving unless driving is allowed.
        return !allowDriving
    }
}
