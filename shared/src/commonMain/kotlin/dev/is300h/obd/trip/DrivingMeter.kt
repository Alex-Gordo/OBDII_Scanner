package dev.is300h.obd.trip

/** Collects [TripDriving] from the samples of a trip. */
internal class DrivingMeter {
    private var movingMs = 0L
    private var standingMs = 0L
    private var topSpeed = 0
    private val pace = PaceMeter()
    private var counterStart: Int? = null
    private var counterEnd: Int? = null

    fun add(sample: TripSample, dtMs: Long) {
        val speed = sample.speedKmh
        if (speed != null) {
            if (speed > 0) movingMs += dtMs else standingMs += dtMs
            topSpeed = maxOf(topSpeed, speed)
        }
        pace.add(speed, sample.speedAtMs)
        sample.counterKm?.takeIf { it < COUNTER_FULL }?.let(::count)
    }

    private fun count(km: Int) {
        val last = counterEnd
        // The counter restarts when codes are cleared. The distance before that is not known any more.
        if (counterStart == null || (last != null && km < last)) counterStart = km
        counterEnd = km
    }

    fun snapshot() = TripDriving(movingMs, standingMs, topSpeed, pace.hardestAccel, pace.hardestBrake, counterStart, counterEnd)

    private companion object {
        /** The highest number that fits. The counter stops there. */
        const val COUNTER_FULL = 65_535
    }
}

/**
 * Strongest speed-up and slow-down. Speed arrives in whole km/h, so two readings close together
 * say little: at one second apart, 1 km/h of rounding is a third of a brisk start. Each value covers three seconds or more.
 */
internal class PaceMeter {
    private val recent = ArrayDeque<Pair<Long, Int>>()
    var hardestAccel: Double? = null
        private set
    var hardestBrake: Double? = null
        private set

    fun add(speedKmh: Int?, atMs: Long) {
        val last = recent.lastOrNull()
        if (speedKmh == null || (last != null && atMs - last.first > MAX_GAP_MS)) recent.clear()
        if (speedKmh == null || atMs == recent.lastOrNull()?.first) return
        recent.addLast(atMs to speedKmh)
        // Keep one reading that is old enough, and everything after it.
        while (recent.size > 2 && atMs - recent[1].first >= WINDOW_MS) recent.removeFirst()
        val (fromMs, from) = recent.first()
        if (atMs - fromMs < WINDOW_MS) return
        val rate = (speedKmh - from) * 1000.0 / (atMs - fromMs)
        // More than tyres can do is a wrong reading.
        if (rate > 0 && rate < MAX_ACCEL) hardestAccel = maxOf(hardestAccel ?: 0.0, rate)
        if (rate < 0 && -rate < MAX_BRAKE) hardestBrake = maxOf(hardestBrake ?: 0.0, -rate)
    }

    private companion object {
        const val WINDOW_MS = 3_000L
        const val MAX_GAP_MS = 6_000L
        const val MAX_ACCEL = 25.0
        const val MAX_BRAKE = 45.0
    }
}
