package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import dev.is300h.obd.audio.AudioMeasurement
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.share

@Composable
internal fun AudioAdvice(current: AudioMeasurement, state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    if (state.audioDspMode) {
        SectionTitle("DSP filters")
        Hint(
            state.audioDspText.ifBlank { "Measure or run demo to propose filters." },
        )
        DialButton("Export DSP filters", {
                viewModel.proposeAudioDsp()?.let { file ->
                    context.share(viewModel, file, "text/plain", "Share DSP proposal")
                }
        }, Modifier.fillMaxWidth())
    } else {
        Text("Advice: ${current.tone.summary()}")
        current.balance?.let { Text(it.summary()) }
        Text(
            "Bass error ${"%.1f".format(current.tone.bassErrorDb)} dB · " +
                "mid ${"%.1f".format(current.tone.midErrorDb)} dB · " +
                "treble ${"%.1f".format(current.tone.trebleErrorDb)} dB",
        )
    }
}
