package dev.is300h.obd.audio

/** Demo rev with simulated gears: pull away, up through four gears, then brake to a stop. */
object EngineDemoRun {
    const val SECONDS = 17f

    private val SPEED = listOf(1.2f to 0f, 3.4f to 56f, 5.0f to 84f, 7.8f to 116f, 9.2f to 128f, 10.4f to 124f, 16.2f to 0f)
    private val PEDAL = listOf(1.1f to 0f, 1.4f to 0.9f, 9.0f to 0.9f, 9.2f to 0f)

    fun speedKmh(t: Float) = along(SPEED, t)
    fun pedal(t: Float) = along(PEDAL, t)

    private fun along(points: List<Pair<Float, Float>>, t: Float): Float {
        if (t <= points.first().first) return points.first().second
        val end = points.indexOfFirst { t < it.first }
        if (end < 0) return points.last().second
        val (t0, v0) = points[end - 1]
        val (t1, v1) = points[end]
        return v0 + (v1 - v0) * (t - t0) / (t1 - t0)
    }
}
