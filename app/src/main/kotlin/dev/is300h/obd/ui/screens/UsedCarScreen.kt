package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.share

@Composable
internal fun UsedCarScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Page {
        Text("Reads stored/pending/permanent DTCs, readiness, MIL, distance since clear, and a hybrid snapshot. Codes are never cleared.")
        DialButton(if (state.checks.runningUsedCar) "Asking the car…" else "Run check", viewModel::runUsedCarCheck, Modifier.fillMaxWidth(), main = state.usedCar == null, enabled = state.connectedName != null && !state.checks.runningUsedCar)
        if (state.connectedName == null) Text("Connect to a car first.")
        state.usedCar?.let { report ->
            PanelCard { Text(report.toText(reportTime(report.timestampMs)), fontSize = 14.sp) }
            state.usedCarFile?.let { file ->
                DialButton("Share PDF / text", {
                    val mime = if (file.extension == "pdf") "application/pdf" else "text/plain"
                    context.share(viewModel, file, mime, "Share report")
                }, Modifier.fillMaxWidth(), main = true)
            }
        }
    }
}
