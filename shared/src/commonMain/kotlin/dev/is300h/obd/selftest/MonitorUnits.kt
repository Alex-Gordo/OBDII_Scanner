package dev.is300h.obd.selftest

import dev.is300h.obd.elm.Fmt

/** Turns raw Mode 06 numbers into values. Only common units are listed, the rest stay raw numbers. */
internal object MonitorUnits {
    private class Scale(val factor: Double, val decimals: Int, val unit: String, val offset: Double = 0.0)

    private val scales = mapOf(
        0x01 to Scale(1.0, 0, ""), 0x81 to Scale(1.0, 0, ""), 0x24 to Scale(1.0, 0, ""),
        0x0A to Scale(0.000122, 3, " V"), 0x8A to Scale(0.000122, 3, " V"),
        0x0B to Scale(0.001, 3, " V"), 0x8B to Scale(0.001, 3, " V"),
        0x0C to Scale(0.01, 2, " V"), 0x8C to Scale(0.01, 2, " V"),
        0x0E to Scale(0.001, 3, " A"), 0x8E to Scale(0.001, 3, " A"),
        0x10 to Scale(0.001, 3, " s"), 0x90 to Scale(0.001, 3, " s"), 0x12 to Scale(1.0, 0, " s"),
        0x14 to Scale(1.0, 0, " Ω"), 0x16 to Scale(0.1, 1, " °C", offset = -40.0), 0x96 to Scale(0.1, 1, " °C"),
        0x17 to Scale(0.01, 2, " kPa"), 0xFD to Scale(0.001, 3, " kPa"), 0xFE to Scale(0.00025, 3, " kPa"),
        0x1C to Scale(0.01, 2, "°"), 0x9C to Scale(0.01, 2, "°"),
        0x1E to Scale(2.0 / 65535, 3, ""), 0x20 to Scale(0.00390625, 3, ""),
    )

    /** Units from 0x80 up carry signed numbers. */
    fun isSigned(unit: Int): Boolean = unit >= 0x80

    fun format(unit: Int, raw: Int): String {
        val scale = scales[unit] ?: return "$raw (raw)"
        return Fmt.fixed(raw * scale.factor + scale.offset, scale.decimals) + scale.unit
    }
}
