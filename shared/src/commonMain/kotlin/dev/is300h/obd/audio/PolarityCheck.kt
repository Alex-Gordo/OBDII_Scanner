package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt

enum class PolarityConfig { A, B }

enum class PolarityTestKind { DOOR_AB, LEFT_RIGHT }

data class ToneLevel(val hz: Double, val db: Double)

data class PolarityCapture(
    val kind: PolarityTestKind,
    val config: PolarityConfig,
    val levels: List<ToneLevel>,
) {
    fun averageDb(): Double = if (levels.isEmpty()) -120.0 else levels.map { it.db }.average()
}

data class PolarityRecommendation(
    val winner: PolarityConfig,
    val deltaDb: Double,
    val criticalHz: Double?,
    val summary: String,
)

/**
 * A/B polarity helper for the Stage 1 front stage.
 * Door-to-dash tones cover the unverified bass-blocker region (~300/500/700 Hz)
 * and the critical 2.5–4 kHz handoff. Left/right uses mono bass.
 * The louder, more solid capture wins. Phone-mic level is relative.
 */
object PolarityCheck {
    val DOOR_TONES_HZ = listOf(300.0, 500.0, 700.0, 2500.0, 3150.0, 4000.0)
    const val MONO_BASS_HZ = 70.0
    val LEFT_RIGHT_TONES_HZ = listOf(MONO_BASS_HZ)

    fun tones(kind: PolarityTestKind): List<Double> = when (kind) {
        PolarityTestKind.DOOR_AB -> DOOR_TONES_HZ
        PolarityTestKind.LEFT_RIGHT -> LEFT_RIGHT_TONES_HZ
    }

    fun instruction(kind: PolarityTestKind, next: PolarityConfig): String = when (kind) {
        PolarityTestKind.DOOR_AB -> if (next == PolarityConfig.A) {
            "Config A: doors as currently wired. Sit in the driver seat and measure."
        } else {
            "Flip polarity on the door woofers only, then measure config B."
        }
        PolarityTestKind.LEFT_RIGHT -> if (next == PolarityConfig.A) {
            "Left/right check, config A: both door woofers as wired. Play mono bass."
        } else {
            "Reverse one door woofer, then measure config B with the same mono bass."
        }
    }

    fun levelsFromMono(
        pcm: ShortArray,
        sampleRate: Int,
        tonesHz: List<Double>,
        toneSeconds: Double = 0.7,
        gapSeconds: Double = 0.15,
    ): List<ToneLevel> {
        val toneFrames = (toneSeconds * sampleRate).toInt()
        val gapFrames = (gapSeconds * sampleRate).toInt()
        // Bluetooth output can lag the capture by a few hundred milliseconds.
        // Measure from the first tone onset, not from the start of the buffer.
        var offset = toneOnset(pcm, sampleRate)
        return tonesHz.map { hz ->
            val start = (offset + toneFrames / 4).coerceAtMost(pcm.size)
            val end = (offset + toneFrames * 3 / 4).coerceAtMost(pcm.size)
            val slice = if (end > start) ToneAnalysis.pcmToDouble(pcm.copyOfRange(start, end)) else DoubleArray(0)
            offset += toneFrames + gapFrames
            ToneLevel(hz, ToneAnalysis.levelDb(slice, sampleRate, hz))
        }
    }

    /** First window whose energy rises above the leading noise floor. */
    internal fun toneOnset(pcm: ShortArray, sampleRate: Int): Int {
        if (pcm.isEmpty() || sampleRate <= 0) return 0
        val win = (sampleRate / 100).coerceAtLeast(32)
        val windows = pcm.size / win
        if (windows < 3) return 0
        val energy = DoubleArray(windows) { index ->
            var sum = 0.0
            val start = index * win
            for (i in start until start + win) {
                val v = pcm[i] / 32768.0
                sum += v * v
            }
            sum / win
        }
        val lead = energy.take(minOf(8, windows)).sorted()
        val floor = lead[lead.size / 2].coerceAtLeast(1e-8)
        val threshold = floor * 8.0
        val hit = energy.indexOfFirst { it > threshold && it > 1e-5 }
        return if (hit <= 0) 0 else hit * win
    }

    fun demoCapture(kind: PolarityTestKind, config: PolarityConfig): PolarityCapture {
        val levels = tones(kind).map { hz ->
            val base = if (kind == PolarityTestKind.LEFT_RIGHT) -16.0 else -22.0
            val bump = if (config == PolarityConfig.B) 2.4 else 0.0
            val handoff = if (hz >= 2500.0 && config == PolarityConfig.A) -1.5 else 0.0
            ToneLevel(hz, base + bump + handoff)
        }
        return PolarityCapture(kind, config, levels)
    }

    fun recommend(a: PolarityCapture, b: PolarityCapture): PolarityRecommendation {
        val shared = a.levels.mapNotNull { left ->
            val right = b.levels.firstOrNull { it.hz == left.hz } ?: return@mapNotNull null
            Triple(left.hz, left.db, right.db)
        }
        val critical = shared.maxByOrNull { kotlin.math.abs(it.third - it.second) }
        val avgA = if (shared.isEmpty()) a.averageDb() else shared.map { it.second }.average()
        val avgB = if (shared.isEmpty()) b.averageDb() else shared.map { it.third }.average()
        val winner = if (avgB > avgA) PolarityConfig.B else PolarityConfig.A
        val delta = kotlin.math.abs(avgB - avgA)
        val band = critical?.let { "${Fmt.fixed(it.first, 0)} Hz" } ?: "the test tones"
        val summary = "Keep config ${winner.name}. It measured ${Fmt.fixed(delta, 1)} dB louder on average. " +
            "Largest A/B change was at $band. Confirm by ear for a solid, centered image."
        return PolarityRecommendation(winner, delta, critical?.first, summary)
    }
}
