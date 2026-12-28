package dev.is300h.obd.ui.screens

import android.content.Intent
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
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

@Composable
internal fun LogScreen(state: ObdUiState, viewModel: ObdViewModel) {
    val context = LocalContext.current
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("CSV session log", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startLogging, enabled = !state.logging && state.connectedName != null) { Text("Start") }
            Button(onClick = viewModel::stopLogging, enabled = state.logging) { Text("Stop") }
            Button(
                onClick = { viewModel.shareLogIntent()?.let { context.startActivity(Intent.createChooser(it, "Share file")) } },
                enabled = state.lastLog != null,
            ) { Text("Share") }
        }
        Button(onClick = {
            val file = viewModel.exportYearlyFuel()
            context.share(viewModel, file, "text/csv", "Share yearly fuel CSV")
        }) { Text("Export yearly fuel CSV") }
        Text(if (state.logging) "Logging…" else "Idle")
        state.lastLog?.let { Text(it.absolutePath, style = MaterialTheme.typography.bodySmall) }
    }
}
