package dev.is300h.obd.ui.audio

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.sp
import dev.is300h.obd.audio.AudioStage
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.TargetCurveKind
import dev.is300h.obd.lfa.Explained
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.SwitchRow
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.SectionTitle

/** The speaker setup, how to measure, and head-unit or DSP advice. */
@Composable
internal fun AudioSetupSection(state: ObdUiState, viewModel: ObdViewModel) {
    SectionTitle("Your speakers")
    val preset = AudioSystemPresets.byStage(state.audioStage)
    Choices(AudioSystemPresets.ALL.map { it.stage to it.title }, state.audioStage, viewModel::setAudioStage)
    Explained(
        startOpen = false,
        headline = {
            Text("Tuning notes for this setup", color = Silver, fontSize = 15.sp)
            Hint(preset.summary)
        },
    ) { preset.tuningNotes().forEach { Hint(it) } }
    Hint(
        "This screen measures and recommends steps. It does not change the car. " +
            "Phone mics are uncalibrated. Put the phone at the driver head, connect Bluetooth audio, and use a comfortable volume.",
    )
    Text(state.audioStatus)
    SwitchRow("DSP mode", state.audioDspMode, viewModel::setAudioDspMode, enabled = state.audioStage == AudioStage.STAGE3_DSP)
    Hint(
        if (state.audioDspMode) {
            "DSP mode proposes parametric filters for an aftermarket processor. It replaces the 3-band head-unit advice."
        } else {
            "Head-unit mode recommends Bass, Mid, and Treble steps for the factory radio."
        },
    )
}

@Composable
internal fun AudioTargetChips(state: ObdUiState, viewModel: ObdViewModel) = Choices(
    listOf(TargetCurveKind.CAR_HOUSE to "Car house", TargetCurveKind.FLAT to "Flat", TargetCurveKind.ROCK_METAL to "Rock/metal"),
    state.audioTarget, viewModel::setAudioTarget,
)
