package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

@Composable
internal fun HealthScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Battery health report", style = MaterialTheme.typography.titleMedium)
        Text("Guided rest → load → rest test. Drive only when it is safe.")
        Text(state.healthInstruction)
        Text("Phase: ${state.healthPhase}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startHealthTest, enabled = state.connectedName != null) { Text("Start") }
            Button(
                onClick = viewModel::advanceHealthTest,
                enabled = state.healthPhase != HealthPhase.IDLE && state.healthPhase != HealthPhase.DONE,
            ) { Text("Next phase") }
        }
        state.lastHealth?.let { r ->
            Text("Last score ${r.score ?: "—"}${if (r.demo) " (demo, not saved)" else ""} · rest Δ ${fmt(r.restDeltaV)} · load Δ ${fmt(r.loadDeltaV)}")
            r.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            if (r.score != null) Button(onClick = {
                viewModel.exportHealthCertificate()?.let { file ->
                    context.share(viewModel, file, "application/pdf", "Share certificate")
                }
            }) { Text("Share test certificate") }
        }
        Text("Saved reports", style = MaterialTheme.typography.titleSmall)
        state.healthReports.reversed().forEach { r ->
            Text("${reportTime(r.timestampMs)} ${r.profileId} score ${r.score ?: "—"} restΔ ${fmt(r.restDeltaV)} loadΔ ${fmt(r.loadDeltaV)}")
        }
        if (state.healthReports.size >= 2) {
            val a = state.healthReports[state.healthReports.lastIndex - 1]
            val b = state.healthReports.last()
            Text(viewModel.compareHealth(a, b))
        }
        val otherProfile = state.healthReports.lastOrNull { it.profileId != state.profile.id }
        val same = state.healthReports.lastOrNull { it.profileId == state.profile.id }
        if (otherProfile != null && same != null) {
            Text("Cross-profile compare:")
            Text(viewModel.compareHealth(otherProfile, same))
        }
    }
}
