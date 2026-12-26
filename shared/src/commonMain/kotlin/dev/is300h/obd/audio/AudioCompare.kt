package dev.is300h.obd.audio

import kotlin.math.abs

data class OverlayBand(
    val centerHz: Double,
    val aDb: Double,
    val bDb: Double,
) {
    val deltaDb: Double get() = bDb - aDb
}

data class SessionOverlay(
    val a: AudioMeasurement,
    val b: AudioMeasurement,
    val bands: List<OverlayBand>,
) {
    val maxAbsDeltaDb: Double
        get() = bands.maxOfOrNull { abs(it.deltaDb) } ?: 0.0

    fun summary(): String =
        "${a.label} vs ${b.label}: largest change ${dev.is300h.obd.elm.Fmt.fixed(maxAbsDeltaDb, 1)} dB"
}

/** Overlay any two saved measurements on the same 1/3-octave centers. */
object AudioCompare {
    fun overlay(a: AudioMeasurement, b: AudioMeasurement): SessionOverlay {
        val bands = a.bands.mapNotNull { left ->
            val right = b.bands.firstOrNull { it.centerHz == left.centerHz } ?: return@mapNotNull null
            OverlayBand(left.centerHz, left.db, right.db)
        }
        return SessionOverlay(a, b, bands)
    }

    fun find(sessions: List<AudioMeasurement>, id: String?): AudioMeasurement? {
        if (id.isNullOrBlank()) return null
        return sessions.firstOrNull { it.id == id }
    }
}
