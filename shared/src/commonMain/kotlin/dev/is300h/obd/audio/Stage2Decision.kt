package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt
import kotlin.math.pow

data class Stage2BandReport(
    val sub50Db: Double,
    val punchDb: Double,
    val punchMinusSubDb: Double,
    val summary: String,
)

/**
 * Objective companion to the by-ear Stage 2 decision, after break-in.
 * Rock/metal punch lives around 60–100 Hz. Energy below ~50 Hz is the
 * sub-bass the doors are not expected to deliver. Ears still decide.
 */
object Stage2Decision {
    fun evaluate(bands: List<RtaBand>): Stage2BandReport {
        val sub = averagePowerDb(bands.filter { it.centerHz < 50.0 })
        val punch = averagePowerDb(bands.filter { it.centerHz in 60.0..100.0 })
        val gap = punch - sub
        val summary = "Below 50 Hz: ${Fmt.fixed(sub, 1)} dB. 60–100 Hz punch: ${Fmt.fixed(punch, 1)} dB. " +
            "Punch is ${Fmt.fixed(gap, 1)} dB above the sub-50 Hz band. " +
            "On this Stage 1 layout, limited output below ~50 Hz is expected. " +
            "Use this with the by-ear check after 10–20 hours, especially on electronic tracks. Ears decide Stage 2."
        return Stage2BandReport(sub, punch, gap, summary)
    }

    private fun averagePowerDb(bands: List<RtaBand>): Double {
        if (bands.isEmpty()) return -120.0
        val power = bands.map { 10.0.pow(it.db / 10.0) }.average()
        return 10.0 * kotlin.math.log10(power.coerceAtLeast(1e-20))
    }
}
