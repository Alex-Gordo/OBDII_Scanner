package dev.is300h.obd.audio

enum class AudioStage {
    STAGE1_HU,
    STAGE2_SUB,
    STAGE3_DSP,
}

/**
 * IS 300h upgrade stages from the owner's roadmap.
 * Stage 1 is head-unit power only: Helix Ci3 6.5" doors, JBL Club 34F dash,
 * door deadening, no amp, no sub, no DSP. The factory HU has no crossover.
 */
data class AudioSystemPreset(
    val stage: AudioStage,
    val title: String,
    val summary: String,
    val hasSub: Boolean,
    val hasDsp: Boolean,
    val huHasCrossover: Boolean,
    val defaultTarget: TargetCurveKind,
) {
    val stage1ControlsOnly: Boolean get() = stage == AudioStage.STAGE1_HU

    fun tuningNotes(): List<String> = when (stage) {
        AudioStage.STAGE1_HU -> listOf(
            "Stage 1: head-unit power only. Helix doors and JBL dash speakers. No amp, sub, or DSP.",
            "The head unit has no crossover or high-pass filter. Recommendations stay within Bass, Mid, Treble, Balance, Fader, and ASL.",
            "Start with the EQ flat. A mild presence tweak or gentle top-end tame is common later for rock/metal.",
            "Keep balance and fader centered. If the dash highs are harsh, an L-pad on the JBLs is the fix, not drowning the doors.",
            "Helix Xmax is small. Without a high-pass filter, stay under the clean-volume ceiling and do not chase sub-40 Hz.",
            "Find the max clean volume and note the head-unit number. Clipping cooks voice coils.",
        )
        AudioStage.STAGE2_SUB -> listOf(
            "Stage 2 adds a sub and a mono amp. The head unit still cannot drive a sub by itself.",
            "Typical starting low-pass is 70–80 Hz. Check 0° and 180° sub phase.",
            "Watch 12 V system voltage. The IS 300h has no alternator; a DC-DC converter feeds the aux battery.",
            "Keep the head unit below clipping and set amp gain to the sub RMS, not by ear alone.",
        )
        AudioStage.STAGE3_DSP -> listOf(
            "Stage 3 adds a DSP after the amp. Time alignment matters most at the 2.5–4 kHz door-to-dash handoff.",
            "DSP mode may propose parametric filters. The factory head unit still cannot load them.",
            "A DSP improves the handoff. It does not create reference imaging from dash-corner coax speakers.",
        )
    }
}

object AudioSystemPresets {
    val STAGE1 = AudioSystemPreset(
        stage = AudioStage.STAGE1_HU,
        title = "Stage 1 · HU only",
        summary = "Helix Ci3 doors + JBL Club 34F dash, deadened doors, head-unit power.",
        hasSub = false,
        hasDsp = false,
        huHasCrossover = false,
        defaultTarget = TargetCurveKind.ROCK_METAL,
    )
    val STAGE2 = AudioSystemPreset(
        stage = AudioStage.STAGE2_SUB,
        title = "Stage 2 · sub + mono amp",
        summary = "Deferred until after Stage 1 break-in. Needs an amplifier and hybrid 12 V care.",
        hasSub = true,
        hasDsp = false,
        huHasCrossover = false,
        defaultTarget = TargetCurveKind.ROCK_METAL,
    )
    val STAGE3 = AudioSystemPreset(
        stage = AudioStage.STAGE3_DSP,
        title = "Stage 3 · DSP",
        summary = "Optional DSP after Stage 2. Parametric EQ and time alignment.",
        hasSub = true,
        hasDsp = true,
        huHasCrossover = true,
        defaultTarget = TargetCurveKind.ROCK_METAL,
    )

    val ALL = listOf(STAGE1, STAGE2, STAGE3)

    fun byStage(stage: AudioStage): AudioSystemPreset = ALL.first { it.stage == stage }

    val SESSION_LABELS = listOf(
        "stock + JBL dash (before doors)",
        "after Helix + deadening",
        "after 1 week",
        "stock baseline",
        "new speakers",
    )
}
