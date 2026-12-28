package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun CleanVolumeSection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    var volumeText by rememberSaveable { mutableStateOf("20") }
    Text("Max clean volume", style = MaterialTheme.typography.titleSmall)
    Text(CleanVolumeFinder.CAVEAT, style = MaterialTheme.typography.bodySmall)
    val volume = volumeText.trim().toIntOrNull()
    OutlinedTextField(
        volumeText,
        { volumeText = it },
        label = { Text("Head-unit volume") },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        isError = volume == null,
        supportingText = if (volume == null) ({ Text("Enter a whole number") }) else null,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
    val ready = !state.audioBusy && volume != null
    Button(onClick = { withMic { volume?.let { viewModel.addVolumeStep(it, false) } } }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
        Text("Measure this volume")
    }
    Button(onClick = { volume?.let { viewModel.addVolumeStep(it, true) } }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
        Text("Demo volume step")
    }
    state.volumeSteps.forEach { step ->
        Text("Vol ${step.huVolume}: THD ${"%.1f".format(step.thd * 100.0)}% · ${"%.1f".format(step.fundamentalDb)} dB")
    }
    Text(state.volumeSummary, style = MaterialTheme.typography.bodySmall)
    TextButton(onClick = viewModel::clearVolumeSteps) { Text("Clear volume steps") }
}
