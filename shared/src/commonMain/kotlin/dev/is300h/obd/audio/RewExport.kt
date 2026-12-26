package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt

/**
 * REW can import a text file of frequency and SPL, one pair per line.
 * Comment lines start with `*`. Phone-mic levels are relative dB written in
 * the SPL column; they are not a calibrated sound-pressure measurement.
 */
object RewExport {
    fun text(measurement: AudioMeasurement): String = buildString {
        appendLine("* OBDII Scanner measurement")
        appendLine("* Label: ${measurement.label}")
        appendLine("* Profile: ${measurement.profileId}")
        appendLine("* Target: ${measurement.target.name}")
        appendLine("* Phone mic. Values are relative dB in the SPL column, not calibrated SPL.")
        appendLine("* Freq(Hz) SPL(dB)")
        measurement.bands.forEach { band ->
            appendLine("${Fmt.fixed(band.centerHz, 1)} ${Fmt.fixed(band.db, 2)}")
        }
    }

    fun csv(measurement: AudioMeasurement): String = buildString {
        appendLine("frequency_hz,spl_db")
        measurement.bands.forEach { band ->
            appendLine("${Fmt.fixed(band.centerHz, 1)},${Fmt.fixed(band.db, 2)}")
        }
    }
}
