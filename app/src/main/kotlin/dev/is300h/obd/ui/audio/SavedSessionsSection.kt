package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.AudioCompare
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.share

@Composable
internal fun SavedSessionsSection(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    SectionTitle("Saved sessions")
    val sessions = state.audioSessions.filter { it.profileId == state.profile.id }
    if (sessions.isEmpty()) Hint("No saved sessions yet.")
    sessions.reversed().forEach { session ->
        Text("${session.label} · ${reportTime(session.timestampMs)}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DialButton("Compare A", { viewModel.selectAudioCompare(0, session.id) })
            DialButton("Compare B", { viewModel.selectAudioCompare(1, session.id) })
            DialButton("REW", {
                    viewModel.exportAudioRew(session.id)?.let { file ->
                        context.share(viewModel, file, "text/plain", "Share REW text")
                    }
            })
            DialButton("CSV", {
                    viewModel.exportAudioSession(session.id)?.let { file ->
                        context.share(viewModel, file, "text/csv", "Share audio CSV")
                    }
            })
        }
    }
    val curveA = AudioCompare.find(sessions, state.audioCompareA)
    val curveB = AudioCompare.find(sessions, state.audioCompareB)
    if (curveA != null && curveB != null) {
        val overlay = AudioCompare.overlay(curveA, curveB)
        Text(overlay.summary())
        RtaChart(curveA.bands, curveB.bands, TargetCurve.bands(curveA.target))
    }
}
