package dev.is300h.obd.ui

import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.lfa.ClusterAudio
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.ClusterSound

/** The latest sound measurement of this car model. After a restart that is the last saved one. */
internal fun liveAudio(state: ObdUiState): ClusterAudio {
    fun fits(it: AudioMeasurement) = it.profileId == state.profile.id && it.bands.isNotEmpty()
    val shown = state.audioCurrent?.takeIf(::fits)
        ?: state.audioSessions.filter { fits(it) && !it.demo }.maxByOrNull { it.timestampMs }
    return ClusterAudio(
        stage = when (state.audioStage) {
            AudioStage.STAGE1_HU -> "Stage 1 · head unit"
            AudioStage.STAGE2_SUB -> "Stage 2 · subwoofer"
            AudioStage.STAGE3_DSP -> "Stage 3 · DSP"
        },
        // The advice was worked out for the target of the measurement, which may have changed since.
        target = when (shown?.target ?: state.audioTarget) {
            TargetCurveKind.ROCK_METAL -> "Rock / metal"
            TargetCurveKind.CAR_HOUSE -> "Car house"
            TargetCurveKind.FLAT -> "Flat"
        },
        sound = shown?.let { sound(it, state.audioDspMode) },
    )
}

/** Measuring needs no car, so a measurement replaces the example on the demo dial too. */
internal fun ClusterReading.withOwnSound(state: ObdUiState): ClusterReading =
    liveAudio(state).takeIf { it.sound != null }?.let { copy(audio = it) } ?: this

private fun sound(measurement: AudioMeasurement, dspMode: Boolean) = ClusterSound(
    source = if (measurement.demo) "Demo measurement, not your car" else "Measured ${time("d MMM yyyy, HH:mm", measurement.timestampMs)}",
    advice = if (dspMode) {
        "DSP filters, see car audio tuning"
    } else {
        listOfNotNull(measurement.tone.summary(), measurement.balance?.summary()).joinToString(". ")
    },
    rtaDb = measurement.bands.map { it.db.toFloat() },
    targetDb = TargetCurve.bands(measurement.target).map { it.db.toFloat() },
)
