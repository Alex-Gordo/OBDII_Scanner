package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.SectionTitle

@Composable
internal fun AudioScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var label by rememberSaveable { mutableStateOf("after Helix + deadening") }
    val withMic = rememberMicAction { viewModel.noteAudioStatus("Microphone permission is required for a live measure. Demo still works.") }
    Page {
        AudioSetupSection(state, viewModel)
        SectionTitle("Target sound")
        AudioTargetChips(state, viewModel)
        MeasureButtons(state, viewModel, withMic)
        state.audioCurrent?.let { AudioResultSection(it, label, { text -> label = text }, state, viewModel) }
        SavedSessionsSection(state, viewModel)
        PolaritySection(state, viewModel, withMic)
        CleanVolumeSection(state, viewModel, withMic)
        RattleSection(state, viewModel, withMic)
        StageTwoSection(state, viewModel)
        MicCalibrationSection(state, viewModel)
    }
}

@Composable
private fun MeasureButtons(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    DialButton(if (state.audioBusy) "Measuring…" else "Measure tone", { withMic { viewModel.measureAudio(false) } }, Modifier.fillMaxWidth(), main = true, enabled = !state.audioBusy)
    DialButton("Measure tone and left/right balance", { withMic { viewModel.measureAudio(true) } }, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    DialButton("Demo measurement", viewModel::runAudioDemo, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
}

@Composable
private fun StageTwoSection(state: ObdUiState, viewModel: ObdViewModel) {
    SectionTitle("Stage 2 decision")
    DialButton("Compare sub-50 Hz vs 60–100 Hz", viewModel::evaluateStage2, Modifier.fillMaxWidth())
    if (state.stage2Summary.isNotBlank()) Hint(state.stage2Summary)
}

@Composable
private fun MicCalibrationSection(state: ObdUiState, viewModel: ObdViewModel) {
    var cal by remember(state.audioCalibration) { mutableStateOf(state.audioCalibration) }
    OutlinedTextField(
        cal,
        { cal = it },
        label = { Text("REW mic calibration (Hz dB)") },
        modifier = Modifier.fillMaxWidth(),
        minLines = 3,
    )
    DialButton("Save calibration", { viewModel.saveAudioCalibration(cal) })
    Hint(
        "RECORD_AUDIO is requested only when you start a live measure. Demo mode does not use the mic.",
    )
}
