package dev.is300h.obd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun EngineSoundPanel(
    state: ObdUiState,
    viewModel: ObdViewModel,
    dark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val label = if (dark) Color(0xFFE6EDF2) else MaterialTheme.colorScheme.onSurface
    val muted = if (dark) Color(0xFF9AA7B2) else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .fillMaxWidth()
            // The settings screen already scrolls. A second scroll inside it crashes the app.
            .then(if (dark) Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()) else Modifier)
            .then(if (dark) Modifier.background(Color(0xE6080B10)).padding(12.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("Engine sound", color = label, style = MaterialTheme.typography.titleSmall)
        EngineSourceControls(state, viewModel, label, muted)
        EngineOutputControls(state, viewModel, label, muted)
        EngineSyncControls(state, viewModel, label, muted)
        if (state.engineAudioPaused) {
            Text("Paused for a call or another audio prompt.", color = muted)
        } else if (state.engineAudioDucked) {
            Text("Ducked for a navigation prompt.", color = muted)
        }
        EnginePlayRules(state, viewModel, label, muted)
    }
}
