package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.is300h.obd.audio.PolarityConfig
import dev.is300h.obd.audio.PolarityTestKind
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle

@Composable
internal fun PolaritySection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    SectionTitle("Polarity A/B")
    Hint(state.polarityAdvice.ifBlank { "Measure config A, flip door-woofer polarity, then measure config B." })
    Choices(listOf(PolarityTestKind.DOOR_AB to "Door to dash", PolarityTestKind.LEFT_RIGHT to "Left/right bass"), state.polarityKind, viewModel::setPolarityKind)
    DialButton("Measure polarity A", { withMic { viewModel.measurePolarity(PolarityConfig.A, false) } }, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    DialButton("Measure polarity B", { withMic { viewModel.measurePolarity(PolarityConfig.B, false) } }, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    DialButton("Demo polarity A/B", viewModel::demoPolarity, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
}
