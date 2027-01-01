package dev.is300h.obd.audio

/** How much later than the phone believes the sound of one Bluetooth [output] is really heard. */
data class SpeakerDelay(val output: String, val ms: Float)

/** The automatic speaker check, as the screen shows it. */
data class SoundCheck(
    val positions: Int = 3,
    val running: Boolean = false,
    /** What happens now, or how it ended. */
    val status: String = "",
    /** Set when the last check gave no result. */
    val failed: Boolean = false,
    /** The result on the page comes from this check, not from an earlier one. */
    val fresh: Boolean = false,
    val notes: List<SoundNote> = emptyList(),
)

/** One thing that the check found, in words. A [warning] needs a look. */
data class SoundNote(val label: String, val value: String, val meaning: String, val warning: Boolean = false)

/** What to do about a recording that can't be used, and how loud to try again. */
object SweepRetry {
    const val START = 0.25
    const val TRIES = 3

    fun louderOrSofter(issue: SweepIssue, amplitude: Double): Double = when (issue) {
        SweepIssue.TOO_LOUD -> amplitude / 3.0
        SweepIssue.NOT_HEARD, SweepIssue.TOO_NOISY -> minOf(amplitude * 1.5, 0.5)
        SweepIssue.CHANGED -> amplitude
    }

    fun advice(issue: SweepIssue): String = when (issue) {
        SweepIssue.NOT_HEARD -> "The phone did not hear the speakers. Check that the car plays Bluetooth audio, and turn up the volume of both phone and car."
        SweepIssue.TOO_LOUD -> "Too loud for the phone's microphone. Turn the car volume down and try again."
        SweepIssue.TOO_NOISY -> "Too much noise around. Turn off the fan, close the windows, turn the volume up a little and try again."
        SweepIssue.CHANGED -> "The sound changed during the check. Hold the phone still, keep quiet and try again."
    }
}
