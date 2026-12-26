package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt

data class VolumeStep(
    val huVolume: Int,
    val fundamentalHz: Double,
    val fundamentalDb: Double,
    val thd: Double,
)

data class CleanVolumeResult(
    val steps: List<VolumeStep>,
    val ceilingVolume: Int?,
    val jumpVolume: Int?,
    val summary: String,
)

/**
 * Max clean volume finder for head-unit power.
 * The user reports the head-unit volume number. The app watches phone-mic THD
 * on a 60–80 Hz tone and flags the step where distortion jumps.
 *
 * Phone-mic THD is approximate. Stop if anything sounds strained. Keep volumes
 * reasonable for hearing safety.
 */
object CleanVolumeFinder {
    const val TEST_HZ = 70.0
    const val CAVEAT =
        "Phone-mic THD is approximate, not a lab measurement. Stop if the bass sounds strained, flabby, or the head unit gets hot. Keep the volume reasonable for hearing safety."

    /** Relative jump: THD at least 1.6× the previous step and at least 0.02 higher. */
    fun jumped(previous: VolumeStep, current: VolumeStep): Boolean {
        if (current.thd < 0.04) return false
        return current.thd >= previous.thd * 1.6 && current.thd - previous.thd >= 0.02
    }

    fun evaluate(steps: List<VolumeStep>): CleanVolumeResult {
        val ordered = steps.sortedBy { it.huVolume }
        var jump: VolumeStep? = null
        for (i in 1 until ordered.size) {
            if (jumped(ordered[i - 1], ordered[i])) {
                jump = ordered[i]
                break
            }
        }
        val ceiling = when {
            jump != null -> ordered.lastOrNull { it.huVolume < jump.huVolume }?.huVolume
            ordered.isNotEmpty() -> ordered.last().huVolume
            else -> null
        }
        val summary = when {
            ordered.isEmpty() -> "No volume steps yet. $CAVEAT"
            jump != null ->
                "Distortion jumped at head-unit volume ${jump.huVolume} " +
                    "(THD ${Fmt.fixed(jump.thd * 100.0, 1)}%). Suggested ceiling: ${ceiling ?: "below that step"}. $CAVEAT"
            else ->
                "No THD jump yet through volume ${ordered.last().huVolume}. Do not keep climbing just to find the limit. $CAVEAT"
        }
        return CleanVolumeResult(ordered, ceiling, jump?.huVolume, summary)
    }
}
