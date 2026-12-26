package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt

/** REW-compatible frequency/SPL text, plus a simple CSV of the same curve. */
object RewExport {
    fun text(measurement: AudioMeasurement): String = buildString {
        appendLine("* OBDII Scanner RTA")
        appendLine("* ${measurement.label} ${measurement.profileId} ${measurement.target.name}")
        appendLine("* Phone mic, relative dB, not calibrated SPL unless a mic file was applied")
        measurement.bands.forEach { band ->
            appendLine("${Fmt.fixed(band.centerHz, 1)} ${Fmt.fixed(band.db, 2)}")
        }
    }

    fun csv(measurement: AudioMeasurement): String = buildString {
        appendLine("hz,db")
        measurement.bands.forEach { band ->
            appendLine("${Fmt.fixed(band.centerHz, 1)},${Fmt.fixed(band.db, 2)}")
        }
    }
}
