package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.audio.AudioSystemPresets
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle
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
        Hint("Grey bars are the previous measurement.")
    }
    SoundNotesSection(state.soundCheck.notes)
    SectionTitle("Keep this measurement")
    OutlinedTextField(label, onLabel, label = { Text("Session label") }, modifier = Modifier.fillMaxWidth())
    Choices(AudioSystemPresets.SESSION_LABELS.map { it to it }, label, onLabel)
    DialButton("Save session for ${state.profile.displayName}", { viewModel.saveAudioSession(label) }, Modifier.fillMaxWidth())
    AudioExportButtons(viewModel)
}

@Composable
private fun AudioExportButtons(viewModel: ObdViewModel) {
    val context = LocalContext.current
    DialButton("Export CSV", {
            viewModel.exportAudioSession()?.let { file ->
                context.share(viewModel, file, "text/csv", "Share audio CSV")
            }
    }, Modifier.fillMaxWidth())
    DialButton("Export REW text", {
            viewModel.exportAudioRew()?.let { file ->
                context.share(viewModel, file, "text/plain", "Share REW text")
            }
    }, Modifier.fillMaxWidth())
}
