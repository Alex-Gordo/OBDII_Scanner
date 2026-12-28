package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import dev.is300h.obd.audio.CleanVolumeFinder
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle

@Composable
internal fun CleanVolumeSection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    var volumeText by rememberSaveable { mutableStateOf("20") }
    SectionTitle("Max clean volume")
    Hint(CleanVolumeFinder.CAVEAT)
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
    DialButton("Measure this volume", { withMic { volume?.let { viewModel.addVolumeStep(it, false) } } }, Modifier.fillMaxWidth(), enabled = ready)
    DialButton("Demo volume step", { volume?.let { viewModel.addVolumeStep(it, true) } }, Modifier.fillMaxWidth(), enabled = ready)
    state.volumeSteps.forEach { step ->
        Text("Vol ${step.huVolume}: THD ${"%.1f".format(step.thd * 100.0)}% · ${"%.1f".format(step.fundamentalDb)} dB")
    }
    Hint(state.volumeSummary)
    DialButton("Clear volume steps", viewModel::clearVolumeSteps)
}
