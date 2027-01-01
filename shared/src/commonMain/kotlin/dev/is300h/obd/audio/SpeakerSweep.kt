package dev.is300h.obd.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/** Why a recording can't be used. */
enum class SweepIssue { NOT_HEARD, TOO_LOUD, TOO_NOISY, CHANGED }

/** What one phone position told. Powers are per 1/3-octave band, as in [OctaveRta.CENTERS_HZ]. */
class SweepReading(
    /** Null when that side stayed silent. */
    val left: DoubleArray?,
    val right: DoubleArray?,
    val both: DoubleArray,
    val noise: DoubleArray,
    /** Frames from the start of playback to the first sound in the recording. */
    val delayFrames: Double,
    /** How much later the right side arrives than the left. Null when that can't be told. */
    val rightLaterMs: Double?,
    val bassDistortion: Double?,
    val midDistortion: Double?,
    val aboveNoiseDb: Double,
)

class SweepResult(val reading: SweepReading?, val issue: SweepIssue?)

/** The signal of the speaker check: silence, then a sweep on the left, the right, both, and the left again. */
object SpeakerSweep {
    const val RATE = 48_000
    const val TAIL_SECONDS = 1.3
    private const val MAX_DELAY = RATE
    private const val LEAD = RATE * 7 / 10
    private const val SPACING = RATE * 21 / 10
    private const val LENGTH_SEC = 0.3
    private val ORDER = listOf(ChannelMode.LEFT, ChannelMode.RIGHT, ChannelMode.BOTH, ChannelMode.LEFT)
    private val tone = SweepTone(RATE)

    fun signal(amplitude: Double): ShortArray {
        val out = ShortArray((LEAD + SPACING * ORDER.size) * 2)
        ORDER.forEachIndexed { turn, side ->
            tone.samples.forEachIndexed { i, sample ->
                val frame = LEAD + turn * SPACING + i
                val value = (sample * amplitude.coerceIn(0.0, 0.8) * 32_767).toInt().toShort()
                if (side != ChannelMode.RIGHT) out[frame * 2] = value
                if (side != ChannelMode.LEFT) out[frame * 2 + 1] = value
            }
        }
        return out
    }

    fun analyze(recording: ShortArray): SweepResult {
        if (recording.count { abs(it.toInt()) >= 32_600 } > 20) return SweepResult(null, SweepIssue.TOO_LOUD)
        val response = SweepResponse(tone, ToneAnalysis.pcmToDouble(recording))
        val loudness = response.envelope(500.0, 8_000.0)
        val late = SweepArrivals.find(loudness, LEAD, SPACING, ORDER.size, MAX_DELAY) ?: return SweepResult(null, SweepIssue.NOT_HEARD)
        val (left, right, _, again) = late.turns
        // Two sides that cancel each other can be silent together, so its time comes from the sides.
        val first = listOfNotNull(left, right?.minus(SPACING)).minOrNull() ?: return SweepResult(null, SweepIssue.NOT_HEARD)
        val start = (first + 2.0 * SPACING).toInt()

        fun bands(from: Int) = response.spectrum(from - RATE / 100, LENGTH_SEC)
        val together = bands(start)
        val noise = bands(start + RATE / 2)
        val leftBands = left?.let { bands(it.toInt()) }
        val rightBands = right?.let { bands(it.toInt()) }
        val loudest = listOfNotNull(leftBands, rightBands).maxOf { it.mean(250.0, 4_000.0) }
        val above = decibels(loudest / noise.mean(250.0, 4_000.0))
        if (above < 15.0) return SweepResult(null, SweepIssue.TOO_NOISY)
        if (leftBands != null && again != null) {
            val change = decibels(leftBands.mean(250.0, 4_000.0) / bands(again.toInt()).mean(250.0, 4_000.0))
            if (abs(change) > 3.0) return SweepResult(null, SweepIssue.CHANGED)
        }
        val reading = SweepReading(
            left = leftBands?.bands(),
            right = rightBands?.bands(),
            both = together.bands(),
            noise = noise.bands(),
            delayFrames = first - LEAD,
            rightLaterMs = rightLater(left, right, again),
            bassDistortion = distortion(response, start, together, 63.0, 125.0),
            midDistortion = distortion(response, start, together, 250.0, 1_000.0),
            aboveNoiseDb = above,
        )
        return SweepResult(reading, null)
    }

    /** The second sweep on the left shows how far the clocks of phone and car drift apart. */
    private fun rightLater(left: Double?, right: Double?, again: Double?): Double? {
        if (left == null || right == null || again == null) return null
        val drift = again - left - 3.0 * SPACING
        if (abs(drift) > RATE * 0.003) return null
        return ((right - left - SPACING - drift / 3.0) * 1000.0 / RATE).takeIf { abs(it) < 15.0 }
    }

    /** Second and third harmonic against the sound itself. Null when the noise hides them. */
    private fun distortion(response: SweepResponse, start: Int, sound: ResponseSpectrum, lowHz: Double, highHz: Double): Double? {
        val wanted = sound.mean(lowHz, highHz)
        var harmonics = 0.0
        var hiss = 0.0
        for (n in 2..3) {
            val from = start - tone.harmonicLead(n) - RATE / 100
            harmonics += response.spectrum(from, HARMONIC_SEC).mean(lowHz * n, highHz * n)
            hiss += response.spectrum(start + RATE / 2, HARMONIC_SEC).mean(lowHz * n, highHz * n)
        }
        if (hiss / wanted > 0.02 * 0.02) return null
        return sqrt((harmonics - hiss).coerceAtLeast(0.0) / wanted)
    }

    private const val HARMONIC_SEC = 0.07
}

internal fun decibels(powerRatio: Double): Double = 10.0 * log10(powerRatio.coerceAtLeast(1e-20))
