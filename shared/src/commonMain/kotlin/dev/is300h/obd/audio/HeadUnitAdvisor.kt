package dev.is300h.obd.audio

import kotlin.math.roundToInt

data class ToneAdvice(
    val bass: Int,
    val mid: Int,
    val treble: Int,
    val bassErrorDb: Double,
    val midErrorDb: Double,
    val trebleErrorDb: Double,
) {
    fun summary(): String {
        fun step(name: String, value: Int): String = when {
            value > 0 -> "$name +$value"
            value < 0 -> "$name $value"
            else -> "$name 0"
        }
        return listOf(step("Bass", bass), step("Mid", mid), step("Treble", treble)).joinToString(", ")
    }
}

data class BalanceAdvice(
    val balance: Int,
    val fader: Int,
    val leftDb: Double?,
    val rightDb: Double?,
    val frontDb: Double?,
    val rearDb: Double?,
) {
    fun summary(): String {
        val bal = when {
            balance > 0 -> "Balance right $balance"
            balance < 0 -> "Balance left ${-balance}"
            else -> "Balance 0"
        }
        val fad = when {
            fader > 0 -> "Fader rear $fader"
            fader < 0 -> "Fader front ${-fader}"
            else -> "Fader 0"
        }
        return "$bal, $fad"
    }
}

/**
 * Maps 1/3-octave error onto the factory Lexus head unit.
 * Bass ~100 Hz, mid ~1 kHz, treble ~10 kHz. One step is treated as about 1.5 dB.
 * The app never writes these settings to the car.
 */
object HeadUnitAdvisor {
    const val DB_PER_STEP = 1.5
    const val MAX_STEP = 5

    fun tone(measured: List<RtaBand>, target: List<RtaBand>): ToneAdvice {
        val bassErr = bandError(measured, target, 63.0, 160.0)
        val midErr = bandError(measured, target, 630.0, 1600.0)
        val trebleErr = bandError(measured, target, 6300.0, 16000.0)
        return ToneAdvice(
            bass = stepFor(bassErr),
            mid = stepFor(midErr),
            treble = stepFor(trebleErr),
            bassErrorDb = bassErr,
            midErrorDb = midErr,
            trebleErrorDb = trebleErr,
        )
    }

    fun balance(
        leftDb: Double?,
        rightDb: Double?,
        frontDb: Double?,
        rearDb: Double?,
    ): BalanceAdvice {
        // Left louder than right: recommend balance toward the right (positive).
        val balance = if (leftDb != null && rightDb != null) stepFor(rightDb - leftDb) else 0
        val fader = if (frontDb != null && rearDb != null) stepFor(rearDb - frontDb) else 0
        return BalanceAdvice(balance, fader, leftDb, rightDb, frontDb, rearDb)
    }

    /**
     * Level of one capture, for comparing left with right. It must not go through
     * [OctaveRta.normalizeMidband], which moves every capture to 0 dB.
     */
    fun levelDb(pcm: ShortArray, sampleRate: Int): Double =
        overallDb(OctaveRta.analyze(OctaveRta.fitPowerOfTwo(ToneAnalysis.pcmToDouble(pcm)), sampleRate))

    fun overallDb(bands: List<RtaBand>): Double {
        val mid = bands.filter { it.centerHz in 250.0..4000.0 }
        return if (mid.isEmpty()) bands.map { it.db }.average() else mid.map { it.db }.average()
    }

    private fun bandError(measured: List<RtaBand>, target: List<RtaBand>, low: Double, high: Double): Double {
        val m = measured.filter { it.centerHz in low..high }
        val t = target.filter { it.centerHz in low..high }
        if (m.isEmpty() || t.isEmpty()) return 0.0
        return m.map { it.db }.average() - t.map { it.db }.average()
    }

    /** Positive error means the band is loud, so recommend a cut. */
    private fun stepFor(errorDb: Double): Int =
        (-errorDb / DB_PER_STEP).roundToInt().coerceIn(-MAX_STEP, MAX_STEP)
}
