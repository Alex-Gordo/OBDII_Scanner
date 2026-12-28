package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle

@Composable
internal fun RattleSection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    SectionTitle("Rattle finder")
    Hint("Slow 20–200 Hz sweep. Useful after door-card reinstall and after heat on the PVC covers.")
    state.rattleHz?.let { Text("Sweep ${"%.0f".format(it)} Hz") }
    DialButton("Start rattle sweep", { withMic { viewModel.runRattleSweep(false) } }, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    DialButton("Demo rattle sweep", { viewModel.runRattleSweep(true) }, Modifier.fillMaxWidth(), enabled = !state.audioBusy)
    DialButton("Rattle heard", viewModel::markRattleHeard, Modifier.fillMaxWidth(), enabled = state.audioBusy)
    if (state.rattleSummary.isNotBlank()) Hint(state.rattleSummary)
}
