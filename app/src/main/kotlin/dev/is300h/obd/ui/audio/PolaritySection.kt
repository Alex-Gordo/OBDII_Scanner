package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.PolarityConfig
import dev.is300h.obd.audio.PolarityTestKind
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun PolaritySection(state: ObdUiState, viewModel: ObdViewModel, withMic: (() -> Unit) -> Unit) {
    Text("Polarity A/B", style = MaterialTheme.typography.titleSmall)
    Text(state.polarityAdvice.ifBlank { "Measure config A, flip door-woofer polarity, then measure config B." }, style = MaterialTheme.typography.bodySmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = state.polarityKind == PolarityTestKind.DOOR_AB,
            onClick = { viewModel.setPolarityKind(PolarityTestKind.DOOR_AB) },
            label = { Text("Door to dash") },
        )
        FilterChip(
            selected = state.polarityKind == PolarityTestKind.LEFT_RIGHT,
            onClick = { viewModel.setPolarityKind(PolarityTestKind.LEFT_RIGHT) },
            label = { Text("Left/right bass") },
        )
    }
    Button(onClick = { withMic { viewModel.measurePolarity(PolarityConfig.A, false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Measure polarity A")
    }
    Button(onClick = { withMic { viewModel.measurePolarity(PolarityConfig.B, false) } }, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) {
        Text("Measure polarity B")
    }
    Button(onClick = viewModel::demoPolarity, enabled = !state.audioBusy, modifier = Modifier.fillMaxWidth()) { Text("Demo polarity A/B") }
}
