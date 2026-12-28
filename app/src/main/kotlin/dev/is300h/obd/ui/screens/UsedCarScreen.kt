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
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

@Composable
internal fun UsedCarScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Used-car check", style = MaterialTheme.typography.titleMedium)
        Text("Reads stored/pending/permanent DTCs, readiness, MIL, distance since clear, and a hybrid snapshot. Codes are never cleared.")
        Button(onClick = viewModel::runUsedCarCheck, enabled = state.connectedName != null && !state.checks.runningUsedCar) {
            Text(if (state.checks.runningUsedCar) "Asking the car…" else "Run check")
        }
        if (state.connectedName == null) Text("Connect to a car first.")
        state.usedCar?.let { report ->
            Text(report.toText(reportTime(report.timestampMs)))
            state.usedCarFile?.let { file ->
                Button(onClick = {
                    val mime = if (file.extension == "pdf") "application/pdf" else "text/plain"
                    context.share(viewModel, file, mime, "Share report")
                }) { Text("Share PDF / text") }
            }
        }
    }
}
