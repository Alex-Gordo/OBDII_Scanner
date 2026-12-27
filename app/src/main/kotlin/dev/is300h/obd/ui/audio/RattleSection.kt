package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun RattleSection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    Text("Rattle finder", style = MaterialTheme.typography.titleSmall)
    Text("Slow 20–200 Hz sweep. Useful after door-card reinstall and after heat on the PVC covers.", style = MaterialTheme.typography.bodySmall)
    state.rattleHz?.let { Text("Sweep ${"%.0f".format(it)} Hz") }
    Button(onClick = { withMic { viewModel.runRattleSweep(false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Start rattle sweep")
    }
    Button(onClick = { viewModel.runRattleSweep(true) }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Demo rattle sweep")
    }
    Button(onClick = viewModel::markRattleHeard, enabled = state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Rattle heard")
    }
    if (state.rattleSummary.isNotBlank()) Text(state.rattleSummary, style = MaterialTheme.typography.bodySmall)
}
