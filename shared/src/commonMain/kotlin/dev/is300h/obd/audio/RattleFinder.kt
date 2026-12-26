package dev.is300h.obd.audio

import kotlin.math.exp
import kotlin.math.ln

data class RattleMarker(
    val hz: Double,
    val buzzRatio: Double,
    val userHeard: Boolean,
)

data class RattleReport(
    val markers: List<RattleMarker>,
    val summary: String,
)

/**
 * Slow 20–200 Hz sweep analysis. A marker is logged when non-harmonic buzz
 * energy spikes, or when the user taps that a rattle was heard.
 * Useful after door-panel reinstall and after heat cycles on PVC covers.
 */
object RattleFinder {
    const val START_HZ = 20.0
    const val END_HZ = 200.0
    const val SPIKE_RATIO = 0.35

    fun sweepHz(elapsedSec: Double, durationSec: Double): Double {
        if (durationSec <= 0.0) return START_HZ
        val t = (elapsedSec / durationSec).coerceIn(0.0, 1.0)
        return START_HZ * exp(t * ln(END_HZ / START_HZ))
    }

    fun analyzeWindow(
        samples: DoubleArray,
        sampleRate: Int,
        hz: Double,
        userHeard: Boolean = false,
    ): RattleMarker? {
        val ratio = ToneAnalysis.nonHarmonicRatio(samples, sampleRate, hz)
        if (!userHeard && ratio < SPIKE_RATIO) return null
        return RattleMarker(hz, ratio, userHeard)
    }

    fun report(markers: List<RattleMarker>): RattleReport {
        val unique = markers.sortedBy { it.hz }
        val summary = if (unique.isEmpty()) {
            "No buzz spike logged. Recheck PVC covers and door cards after a heat cycle."
        } else {
            val freqs = unique.joinToString(", ") { "${it.hz.toInt()} Hz" }
            "Possible rattle or buzz near $freqs. Confirm by ear. Phone-mic buzz detection is approximate."
        }
        return RattleReport(unique, summary)
    }
}
