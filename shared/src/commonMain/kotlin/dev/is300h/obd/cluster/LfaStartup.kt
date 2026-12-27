package dev.is300h.obd.cluster

/** Start-up show: dots run round the dial, the ring joins, the needle sweeps, the gauges fade in. */
object LfaStartup {
    const val DURATION_MS = 2_600
    const val TICK_COUNT = 41

    /** Dots first, then the ring joins, then the needle sweeps to redline and back. */
    fun needleRpm(progress: Float, settleRpm: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        return when {
            p < 0.58f -> 0f
            p < 0.74f -> LfaMath.REDLINE * LfaMath.easeInOutCubic((p - 0.58f) / 0.16f)
            p < 0.90f -> {
                val u = LfaMath.easeInOutCubic((p - 0.74f) / 0.16f)
                LfaMath.REDLINE + (settleRpm - LfaMath.REDLINE) * u
            }
            else -> settleRpm
        }
    }

    /** 0 before a tick lights, 1 once that glowing dot is fully on. Dots run for about 1.5 s. */
    fun dotReveal(progress: Float, index: Int, count: Int = TICK_COUNT): Float {
        val p = progress.coerceIn(0f, 1f)
        if (p >= 0.60f) return 1f
        val start = 0.02f + 0.22f * index / (count - 1).coerceAtLeast(1)
        return ((p - start) / 0.04f).coerceIn(0f, 1f)
    }

    fun ringJoin(progress: Float): Float = ((progress.coerceIn(0f, 1f) - 0.56f) / 0.10f).coerceIn(0f, 1f)

    fun sideGaugeReveal(progress: Float): Float = ((progress.coerceIn(0f, 1f) - 0.82f) / 0.16f).coerceIn(0f, 1f)
}
