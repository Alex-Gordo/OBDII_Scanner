package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.share
import dev.is300h.obd.vehicle.VehicleProfiles

@Composable
internal fun HealthScreen(state: ObdUiState, viewModel: ObdViewModel) = Page {
    Text("Guided rest → load → rest test. Drive only when it is safe.")
    PanelCard {
        Text(state.healthInstruction)
        Hint("Step: ${state.healthPhase.words}")
        val running = state.healthPhase != HealthPhase.IDLE && state.healthPhase != HealthPhase.DONE
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DialButton("Start", viewModel::startHealthTest, Modifier.weight(1f), enabled = state.connectedName != null, main = !running)
            DialButton("Next phase", viewModel::advanceHealthTest, Modifier.weight(1f), enabled = running, main = true)
        }
    }
    state.lastHealth?.let { LastResult(it, viewModel) }
    SectionTitle("Saved reports")
    if (state.healthReports.isEmpty()) Hint("No reports yet.")
    state.healthReports.reversed().forEach { r ->
        PanelCard {
            ValueRows(listOf(reportTime(r.timestampMs) to "score ${r.score ?: "—"}"))
            Hint("${VehicleProfiles.byId(r.profileId).displayName} · rest Δ ${fmt(r.restDeltaV)} · load Δ ${fmt(r.loadDeltaV)}")
        }
    }
    if (state.healthReports.size >= 2) {
        val a = state.healthReports[state.healthReports.lastIndex - 1]
        Text(viewModel.compareHealth(a, state.healthReports.last()))
    }
    val otherProfile = state.healthReports.lastOrNull { it.profileId != state.profile.id }
    val same = state.healthReports.lastOrNull { it.profileId == state.profile.id }
    if (otherProfile != null && same != null) {
        SectionTitle("Compared with the other car")
        Text(viewModel.compareHealth(otherProfile, same))
    }
}

@Composable
private fun LastResult(report: BatteryHealthReport, viewModel: ObdViewModel) = PanelCard {
    val context = LocalContext.current
    HeroRow(
        HeroValue(report.score?.toString() ?: "—", "of 100", if (report.demo) "Last score, demo" else "Last score"),
        HeroValue(num(report.restDeltaV, 2), "V", "Rest Δ"),
        HeroValue(num(report.loadDeltaV, 2), "V", "Load Δ"),
    )
    if (report.demo) Hint("Demo car, simulated and not saved.")
    report.notes.forEach { Hint("• $it") }
    if (report.score != null) DialButton("Share test certificate", {
        viewModel.exportHealthCertificate()?.let { context.share(viewModel, it, "application/pdf", "Share certificate") }
    }, Modifier.fillMaxWidth())
}

private val HealthPhase.words: String get() = when (this) {
    HealthPhase.IDLE -> "not started"
    HealthPhase.REST_BEFORE -> "1 of 3, at rest"
    HealthPhase.LOAD -> "2 of 3, under load"
    HealthPhase.REST_AFTER -> "3 of 3, at rest again"
    HealthPhase.DONE -> "done"
}
