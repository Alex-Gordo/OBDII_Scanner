package dev.is300h.obd.audio

/**
 * Pedal position, 0..1, for a car that does not report it. A positive [powerKw]
 * means the pack is driving the car.
 */
internal fun estimatePedal(speedKmh: Float, slopeKmhPerSec: Float, powerKw: Float): Float {
    if (slopeKmhPerSec < -1.5f || speedKmh < 0.5f) return 0f
    val cruise = 0.05f + speedKmh / 900f
    return (cruise + slopeKmhPerSec.coerceAtLeast(0f) / 18f + powerKw.coerceAtLeast(0f) / 150f).coerceIn(0f, 1f)
}
