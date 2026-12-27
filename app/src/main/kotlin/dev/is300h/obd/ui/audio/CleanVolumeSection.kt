package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun CleanVolumeSection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    var volumeText by remember { mutableStateOf("20") }
    Text("Max clean volume", style = MaterialTheme.typography.titleSmall)
    Text(CleanVolumeFinder.CAVEAT, style = MaterialTheme.typography.bodySmall)
    OutlinedTextField(volumeText, { volumeText = it }, label = { Text("Head-unit volume") }, modifier = Modifier.fillMaxWidth())
    Button(onClick = { withMic { volumeText.toIntOrNull()?.let { viewModel.addVolumeStep(it, false) } } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Measure this volume")
    }
    Button(onClick = { volumeText.toIntOrNull()?.let { viewModel.addVolumeStep(it, true) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Demo volume step")
    }
    state.volumeSteps.forEach { step ->
        Text("Vol ${step.huVolume}: THD ${"%.1f".format(step.thd * 100.0)}% · ${"%.1f".format(step.fundamentalDb)} dB")
    }
    Text(state.volumeSummary, style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = viewModel::clearVolumeSteps) { Text("Clear volume steps") }
}
