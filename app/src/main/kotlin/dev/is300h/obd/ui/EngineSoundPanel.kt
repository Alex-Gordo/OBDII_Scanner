package dev.is300h.obd.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle

/** The simulated engine sound, for the Settings page and for the settings beside the dial. Both already scroll. */
@Composable
fun EngineSoundPanel(state: ObdUiState, viewModel: ObdViewModel) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SectionTitle("Engine sound")
    PanelCard { EngineSourceControls(state, viewModel) }
    PanelCard { EngineOutputControls(state, viewModel) }
    PanelCard { EngineSyncControls(state, viewModel) }
    if (state.engineAudioPaused) {
        Hint("Paused by a call or another app that plays sound. To take the sound back, tap Sound on the dial.")
    } else if (state.engineAudioDucked) {
        Hint("Ducked for a navigation prompt.")
    }
    PanelCard { EnginePlayRules(state, viewModel) }
}
