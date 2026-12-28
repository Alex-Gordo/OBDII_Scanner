package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

/** The advice, chart, saving and export for the current measurement. */
@Composable
internal fun AudioResultSection(
    current: AudioMeasurement,
    label: String,
    onLabel: (String) -> Unit,
    state: ObdUiState,
    viewModel: ObdViewModel,
) {
    AudioAdvice(current, state, viewModel)
    RtaChart(current.bands, state.audioPrevious?.bands, TargetCurve.bands(current.target))
    if (state.audioPrevious != null) {
        Text("Grey bars are the previous measurement.", style = MaterialTheme.typography.bodySmall)
    }
    OutlinedTextField(label, onLabel, label = { Text("Session label") }, modifier = Modifier.fillMaxWidth())
    AudioSystemPresets.SESSION_LABELS.chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { presetLabel ->
                FilterChip(selected = label == presetLabel, onClick = { onLabel(presetLabel) }, label = { Text(presetLabel) })
            }
        }
    }
    Button(onClick = { viewModel.saveAudioSession(label) }, modifier = Modifier.fillMaxWidth()) {
        Text("Save session for ${state.profile.displayName}")
    }
    AudioExportButtons(viewModel)
}

@Composable
private fun AudioExportButtons(viewModel: ObdViewModel) {
    val context = LocalContext.current
    Button(
        onClick = {
            viewModel.exportAudioSession()?.let { file ->
                context.share(viewModel, file, "text/csv", "Share audio CSV")
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Export CSV") }
    Button(
        onClick = {
            viewModel.exportAudioRew()?.let { file ->
                context.share(viewModel, file, "text/plain", "Share REW text")
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Export REW text") }
}
