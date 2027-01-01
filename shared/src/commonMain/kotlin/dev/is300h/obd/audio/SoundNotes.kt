package dev.is300h.obd.audio

import dev.is300h.obd.elm.Fmt
import kotlin.math.abs
import kotlin.math.roundToInt

/** Puts the findings of the speaker check into words. */
object SoundNotes {
    private const val CM_PER_MS = 34.3

    fun of(found: SpeakerFindings, delay: SpeakerDelay?): List<SoundNote> = listOfNotNull(
        silentSide(found),
        wiring(found),
        sides(found),
        arrival(found),
        gap(found),
        bass(found),
        distortion(found),
        delay?.let(::delay),
    )

    private fun silentSide(found: SpeakerFindings): SoundNote? {
        val side = if (found.leftSilent) "left" else if (found.rightSilent) "right" else return null
        return SoundNote(
            "Silent side", "No sound from the $side", "Check the balance setting of the radio first, then the wires of the $side speakers.", warning = true,
        )
    }

    private fun wiring(found: SpeakerFindings): SoundNote? = when {
        found.bassTogether == null -> null
        found.maybeReversed -> SoundNote(
            "Bass of both sides", "They cancel each other",
            "One side may have its two wires swapped. Check it with Polarity A/B, Left/right bass, below.", warning = true,
        )
        found.bassTogether > 0.3 -> SoundNote("Bass of both sides", "They work together", "Both sides push at the same time, so the wiring looks right.")
        else -> SoundNote("Bass of both sides", "Not clear", "The sides neither add up nor cancel. The cabin itself can cause this, so try another position.")
    }

    private fun sides(found: SpeakerFindings): SoundNote? {
        val apart = (found.rightDb ?: return null) - (found.leftDb ?: return null)
        val value = if (abs(apart) < 1.0) "Equally loud" else "${if (apart < 0) "Right" else "Left"} is ${Fmt.fixed(abs(apart), 1)} dB quieter"
        return SoundNote("Left and right", value, "3 dB is easy to hear. Balance can even it out for one seat.")
    }

    private fun arrival(found: SpeakerFindings): SoundNote? {
        val late = found.rightLaterMs ?: return null
        val ms = Fmt.fixed(abs(late), 1)
        if (abs(late) < 0.1) return SoundNote("Timing of the sides", "Both at the same time", "Your head is equally far from both sides.")
        val (near, far) = if (late > 0) "left" to "right" else "right" to "left"
        return SoundNote(
            "Timing of the sides", "The $far is $ms ms later",
            "It is about ${(abs(late) * CM_PER_MS).roundToInt()} cm further away. The factory radio can't correct this. A DSP can: delay the $near side by $ms ms.",
        )
    }

    private fun gap(found: SpeakerFindings): SoundNote? {
        val gap = found.widestGap?.takeIf { abs(it.db) >= 4.0 } ?: return null
        val side = if (gap.db < 0) "right" else "left"
        return SoundNote(
            "Biggest difference", "${Fmt.fixed(abs(gap.db), 0)} dB at ${Fmt.fixed(gap.centerHz, 0)} Hz",
            "There the $side is weaker than at other pitches. Something may block it, or the sound meets its own reflection.",
        )
    }

    private fun bass(found: SpeakerFindings): SoundNote? = when {
        found.bassHidden -> SoundNote(
            "Deepest bass", "Hidden by noise", "The bass was softer than the noise around, so don't trust the Bass advice. Turn up the volume or turn off the fan.", warning = true,
        )
        else -> found.lowestHz?.let {
            SoundNote("Deepest bass", "About ${Fmt.fixed(it, 0)} Hz", "Below this the speakers fade. Many phone microphones also get weak in deep bass.")
        }
    }

    private fun distortion(found: SpeakerFindings): SoundNote? {
        val parts = listOfNotNull(found.bassDistortion?.let { "bass ${percent(it)}" }, found.midDistortion?.let { "voices ${percent(it)}" })
        if (parts.isEmpty()) return null
        val high = (found.bassDistortion ?: 0.0) > 0.1 || (found.midDistortion ?: 0.0) > 0.03
        return SoundNote(
            "Distortion", parts.joinToString(", ").replaceFirstChar { it.uppercase() },
            "Sound that the speakers add by themselves. The phone's microphone adds some too, so compare it at different volumes.", warning = high,
        )
    }

    private fun delay(delay: SpeakerDelay): SoundNote {
        val ms = delay.ms.roundToInt()
        return if (ms < 15) {
            SoundNote("Delay of the speakers", "Already known", "The phone reports the whole delay of ${delay.output}, so the engine sound can follow the needle.")
        } else {
            SoundNote("Delay of the speakers", "$ms ms more than the phone reports", "With Auto sync on, the engine sound on ${delay.output} is started that much earlier, so it fits the needle.")
        }
    }

    private fun percent(part: Double): String = if (part < 0.01) "under 1%" else "${(part * 100).roundToInt()}%"
}
