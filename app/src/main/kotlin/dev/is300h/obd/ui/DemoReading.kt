package dev.is300h.obd.ui

import dev.is300h.obd.lfa.ClusterReading
import kotlin.math.sin

/** A short looping drive for the dial before any adapter has connected. */
internal fun demoReading(t: Float): ClusterReading {
    val phase = t % 16f
    val rpm: Float
    val speed: Float
    val kw: Float
    when {
        phase < 3f -> {
            rpm = 0f
            speed = 0f
            kw = 0f
        }
        phase < 6f -> {
            rpm = 0f
            speed = 18f + phase
            kw = 8f
        }
        phase < 11f -> {
            val u = (phase - 6f) / 5f
            rpm = 900f + 5000f * sin(u * Math.PI).toFloat()
            speed = 36f + 50f * u
            kw = 4f + 18f * u
        }
        else -> {
            rpm = 1400f
            speed = 62f
            kw = -12f
        }
    }
    return ClusterReading(
        rpm = rpm,
        speedKmh = speed,
        packKw = kw,
        gear = if (speed < 1f) "P" else "D",
        connected = true,
        demo = true,
    )
}
