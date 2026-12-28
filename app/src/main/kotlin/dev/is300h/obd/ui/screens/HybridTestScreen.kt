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
import dev.is300h.obd.hybridtest.HybridTestReport
import dev.is300h.obd.hybridtest.ProbeOutcome
import dev.is300h.obd.hybridtest.ProbeResult
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

/** Which hybrid readings does this car answer? Run once, parked, and share the result. */
@Composable
internal fun HybridTestScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    val checks = state.checks
    val hybrid = state.profile.hybridSupported
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Hybrid sensor test", style = MaterialTheme.typography.titleMedium)
        Text("Asks the car once for every hybrid reading known from public lists, and shows which ones it answers. It only reads.")
        Text("Do this parked, in P, with the car in READY. It stops by itself if the car moves.")
        Button(
            onClick = viewModel.hybridTest::check,
            enabled = state.connectedName != null && hybrid && checks.hybridTestProgress == null,
        ) { Text(checks.hybridTestProgress ?: if (checks.hybridTest == null) "Start test" else "Test again") }
        if (state.connectedName == null) Text("Connect to a car first.")
        if (!hybrid) Text("Choose a hybrid car profile first.")
        checks.hybridTest?.let { report ->
            HybridTestAnswer(report)
            Button(onClick = {
                viewModel.hybridTest.export()?.let { context.share(viewModel, it, "text/plain", "Share hybrid sensor test") }
            }) { Text("Share the result") }
        }
    }
}

@Composable
private fun HybridTestAnswer(report: HybridTestReport) {
    val small = MaterialTheme.typography.bodySmall
    Text(report.headline, style = MaterialTheme.typography.titleMedium)
    Text((if (report.demo) "Demo car, simulated · " else "") + "${report.carName} · Checked ${reportTime(report.timestampMs)}", style = small)
    report.stop?.let { Text(it.text, color = MaterialTheme.colorScheme.error) }
    if (report.results.isNotEmpty()) {
        Text("An answer shows that the reading exists, not that its value is right. No answer is normal for many of them.", style = small)
    }
    report.byUnit.forEach { (unit, results) ->
        Text("${unit.title} (${unit.requestId})", style = MaterialTheme.typography.titleSmall)
        results.sortedBy { it.outcome }.forEach { ProbeLine(it) }
    }
    Text(HybridTestReport.CREDIT, style = small)
}

@Composable
private fun ProbeLine(result: ProbeResult) {
    ValueRows(listOf(result.probe.name to result.outcome.title))
    if (result.outcome != ProbeOutcome.SILENT) {
        Text("${result.probe.request}: ${result.detail}", style = MaterialTheme.typography.bodySmall)
    }
}
