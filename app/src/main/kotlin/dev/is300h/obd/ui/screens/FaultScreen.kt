package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

/** Why is the engine light on? The light, each code in plain words, and the moment it happened. */
@Composable
internal fun FaultScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    val checks = state.checks
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Why is the light on?", style = MaterialTheme.typography.titleMedium)
        Text("Asks the car about its engine light, its trouble codes, and what was happening when a fault was stored. Nothing is cleared.")
        Button(onClick = viewModel.faults::check, enabled = state.connectedName != null && !checks.readingFaults) {
            Text(if (checks.readingFaults) "Asking the car…" else if (checks.faults == null) "Check now" else "Check again")
        }
        if (state.connectedName == null) Text("Connect to a car first.")
        checks.faults?.let { report ->
            FaultAnswer(report)
            Button(onClick = {
                viewModel.faults.export()?.let { context.share(viewModel, it, "application/pdf", "Share fault report") }
            }) { Text("Share for the workshop") }
        }
    }
}

@Composable
private fun FaultAnswer(report: FaultReport) {
    val small = MaterialTheme.typography.bodySmall
    Text(report.headline, style = MaterialTheme.typography.titleMedium)
    Text((if (report.demo) "Demo car, simulated · " else "") + "Checked ${reportTime(report.timestampMs)}", style = small)
    if (report.incomplete) Text(FaultReport.INCOMPLETE, color = MaterialTheme.colorScheme.error)
    report.faults.forEach { FaultCard(it, report.frames.filter { frame -> frame.code == it.code }) }
    // A frame can outlive its code, for example after the car dropped the code by itself.
    report.frames.filter { frame -> report.faults.none { it.code == frame.code } }.forEach { FrameValues(it) }
    ModuleCodesCard(report)
    ValueRows(report.history())
    report.unfinishedTests?.let { unfinished ->
        Text(
            if (unfinished.isEmpty()) {
                "The car has finished all its self-tests since the codes were last cleared."
            } else {
                "Self-tests not finished: ${unfinished.joinToString()}. The car could still find a fault there. " +
                    "They finish during normal driving, and start over when codes are cleared."
            },
            style = small,
        )
    }
}
