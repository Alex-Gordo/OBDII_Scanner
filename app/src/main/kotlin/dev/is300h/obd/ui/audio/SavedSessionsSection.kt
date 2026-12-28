package dev.is300h.obd.ui.audio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.audio.AudioCompare
import dev.is300h.obd.audio.TargetCurve
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

@Composable
internal fun SavedSessionsSection(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Text("Saved sessions", style = MaterialTheme.typography.titleSmall)
    val sessions = state.audioSessions.filter { it.profileId == state.profile.id }
    sessions.reversed().forEach { session ->
        Text("${session.label} · ${reportTime(session.timestampMs)}")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { viewModel.selectAudioCompare(0, session.id) }) { Text("Compare A") }
            TextButton(onClick = { viewModel.selectAudioCompare(1, session.id) }) { Text("Compare B") }
            TextButton(
                onClick = {
                    viewModel.exportAudioRew(session.id)?.let { file ->
                        context.share(viewModel, file, "text/plain", "Share REW text")
                    }
                },
            ) { Text("REW") }
            TextButton(
                onClick = {
                    viewModel.exportAudioSession(session.id)?.let { file ->
                        context.share(viewModel, file, "text/csv", "Share audio CSV")
                    }
                },
            ) { Text("CSV") }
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
