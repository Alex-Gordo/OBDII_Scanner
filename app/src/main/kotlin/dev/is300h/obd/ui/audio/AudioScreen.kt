package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun AudioScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var label by rememberSaveable { mutableStateOf("after Helix + deadening") }
    val withMic = rememberMicAction { viewModel.noteAudioStatus("Microphone permission is required for a live measure. Demo still works.") }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Car audio tuning", style = MaterialTheme.typography.titleMedium)
        AudioSetupSection(state, viewModel)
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
    Button(onClick = { withMic { viewModel.measureAudio(false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text(if (state.audioBusy) "Measuring…" else "Measure tone")
    }
    Button(onClick = { withMic { viewModel.measureAudio(true) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Measure tone and left/right balance")
    }
    Button(onClick = viewModel::runAudioDemo, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Demo measurement")
    }
}

@Composable
private fun StageTwoSection(state: ObdUiState, viewModel: ObdViewModel) {
    Text("Stage 2 decision", style = MaterialTheme.typography.titleSmall)
    Button(onClick = viewModel::evaluateStage2, modifier = Modifier.fillMaxWidth()) { Text("Compare sub-50 Hz vs 60–100 Hz") }
    if (state.stage2Summary.isNotBlank()) Text(state.stage2Summary, style = MaterialTheme.typography.bodySmall)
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
    Button(onClick = { viewModel.saveAudioCalibration(cal) }) { Text("Save calibration") }
    Text(
        "RECORD_AUDIO is requested only when you start a live measure. Demo mode does not use the mic.",
        style = MaterialTheme.typography.bodySmall,
    )
}
