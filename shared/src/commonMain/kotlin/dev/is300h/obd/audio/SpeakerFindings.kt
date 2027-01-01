package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.sqrt

/** The result of the speaker check over all phone positions that worked. */
data class SpeakerFindings(
    val positions: Int,
    val bands: List<RtaBand>,
    /** Centres of the bands where the room was louder than the speakers. */
    val hiddenHz: List<Double>,
    val leftDb: Double?,
    val rightDb: Double?,
    /** At the first position, which should be the driver's head. */
    val rightLaterMs: Double?,
    /** The pitch where the two sides differ most, and by how much the right side is louder there. */
    val widestGap: RtaBand?,
    val lowestHz: Double?,
    /** From -1, the two sides cancel each other in the bass, to 1, they add up. */
    val bassTogether: Double?,
    val bassDistortion: Double?,
    val midDistortion: Double?,
    val aboveNoiseDb: Double,
) {
    val leftSilent: Boolean get() = leftDb == null && rightDb != null
    val rightSilent: Boolean get() = rightDb == null && leftDb != null
    val bassHidden: Boolean get() = hiddenHz.count { it in 63.0..160.0 } >= 3
    val maybeReversed: Boolean get() = (bassTogether ?: 0.0) < -0.5

    fun measurement(profileId: String, target: TargetCurveKind, nowMs: Long, calibration: List<CalPoint>): AudioMeasurement {
        val curve = MicCalibration.apply(OctaveRta.smooth(OctaveRta.normalizeMidband(bands)), calibration)
        return AudioMeasurement(
            label = "live",
            timestampMs = nowMs,
            profileId = profileId,
            target = target,
            bands = curve,
            tone = HeadUnitAdvisor.tone(curve, TargetCurve.bands(target)),
            balance = if (leftDb != null && rightDb != null) HeadUnitAdvisor.balance(leftDb, rightDb, null, null) else null,
            demo = false,
            calibrated = calibration.isNotEmpty(),
        )
    }

    companion object {
        private val CENTERS = OctaveRta.CENTERS_HZ

        fun of(readings: List<SweepReading>): SpeakerFindings {
            val both = average(readings.map { it.both })!!
            val noise = average(readings.map { it.noise })!!
            val left = average(readings.mapNotNull { it.left })
            val right = average(readings.mapNotNull { it.right })
            val clear = CENTERS.indices.filter { both[it] > 4.0 * noise[it] }
            val middle = decibels(CENTERS.indices.filter { CENTERS[it] in 250.0..4000.0 }.map { both[it] }.average())
            return SpeakerFindings(
                positions = readings.size,
                bands = CENTERS.indices.map { RtaBand(CENTERS[it], decibels(both[it])) },
                hiddenHz = CENTERS.indices.filter { it !in clear }.map { CENTERS[it] },
                leftDb = left?.let(::level),
                rightDb = right?.let(::level),
                rightLaterMs = readings.first().rightLaterMs,
                widestGap = if (left == null || right == null) null else widestGap(left, right, clear),
                lowestHz = lowest(both, clear, middle),
                bassTogether = if (left == null || right == null || !inStep(readings.first())) null else together(left, right, both, noise),
                bassDistortion = readings.mapNotNull { it.bassDistortion }.averageOrNull(),
                midDistortion = readings.mapNotNull { it.midDistortion }.averageOrNull(),
                aboveNoiseDb = readings.map { it.aboveNoiseDb }.average(),
            )
        }

        /** When one side is much later, correct wiring cancels the bass too, so there is no telling. */
        private fun inStep(first: SweepReading): Boolean = first.rightLaterMs.let { it != null && abs(it) <= 2.5 }

        private fun average(powers: List<DoubleArray>): DoubleArray? =
            if (powers.isEmpty()) null else DoubleArray(CENTERS.size) { band -> powers.sumOf { it[band] } / powers.size }

        private fun level(power: DoubleArray): Double =
            HeadUnitAdvisor.overallDb(CENTERS.indices.map { RtaBand(CENTERS[it], decibels(power[it])) })

        /** Of the pitches that matter for the image, after taking out the overall difference. */
        private fun widestGap(left: DoubleArray, right: DoubleArray, clear: List<Int>): RtaBand? {
            val overall = level(right) - level(left)
            return clear.filter { CENTERS[it] in 200.0..8000.0 }
                .map { RtaBand(CENTERS[it], decibels(right[it] / left[it]) - overall) }
                .maxByOrNull { abs(it.db) }
        }

        /** The lowest pitch of an unbroken run that stays within 10 dB of the middle. */
        private fun lowest(both: DoubleArray, clear: List<Int>, middle: Double): Double? {
            val from = CENTERS.indexOfFirst { it == 250.0 }
            return (from downTo 0).takeWhile { it in clear && decibels(both[it]) > middle - 10.0 }.lastOrNull()?.let { CENTERS[it] }
        }

        /** Two speakers that push together are louder than each one alone. One with swapped wires pulls instead. */
        private fun together(left: DoubleArray, right: DoubleArray, both: DoubleArray, noise: DoubleArray): Double? {
            val bass = CENTERS.indices.filter { CENTERS[it] in 50.0..125.0 && minOf(left[it], right[it]) > 4.0 * noise[it] }
            if (bass.size < 3) return null
            return bass.map { (both[it] - left[it] - right[it]) / (2.0 * sqrt(left[it] * right[it])) }
                .average().coerceIn(-1.0, 1.0)
        }

        private fun List<Double>.averageOrNull(): Double? = if (isEmpty()) null else average()
    }
}
