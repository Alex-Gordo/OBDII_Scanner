package dev.is300h.obd.audio

/**
 * REW-style microphone calibration: lines of `frequency_Hz  dB`.
 * Comment lines starting with `*` or `#` are ignored.
 *
 * Correction: calibrated = measured - mic_response. Phone mics are otherwise
 * uncalibrated, so absolute SPL is not claimed.
 */
data class CalPoint(val hz: Double, val db: Double)

object MicCalibration {
    fun parse(text: String): List<CalPoint> {
        val points = mutableListOf<CalPoint>()
        text.lineSequence().forEach { raw ->
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith("*") || line.startsWith("#") || line.startsWith("\"")) return@forEach
            val parts = line.split(Regex("\\s+|,|;")).filter { it.isNotBlank() }
            if (parts.size < 2) return@forEach
            val hz = parts[0].toDoubleOrNull() ?: return@forEach
            val db = parts[1].toDoubleOrNull() ?: return@forEach
            if (hz > 0.0) points += CalPoint(hz, db)
        }
        return points.sortedBy { it.hz }
    }

    fun correctionDb(points: List<CalPoint>, hz: Double): Double {
        if (points.isEmpty()) return 0.0
        if (hz <= points.first().hz) return points.first().db
        if (hz >= points.last().hz) return points.last().db
        val hi = points.indexOfFirst { it.hz >= hz }
        val a = points[hi - 1]
        val b = points[hi]
        val t = (hz - a.hz) / (b.hz - a.hz)
        return a.db + t * (b.db - a.db)
    }

    fun apply(bands: List<RtaBand>, points: List<CalPoint>): List<RtaBand> {
        if (points.isEmpty()) return bands
        return bands.map { it.copy(db = it.db - correctionDb(points, it.centerHz)) }
    }
}
