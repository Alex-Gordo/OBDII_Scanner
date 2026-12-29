package dev.is300h.obd.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.StatusTag
import dev.is300h.obd.ui.share

/** Records the readings of a drive into a file for a spreadsheet. */
@Composable
internal fun LogScreen(state: ObdUiState, viewModel: ObdViewModel) = Page {
    val context = LocalContext.current
    Text("Records the readings into a file that a spreadsheet can open.")
    PanelCard {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatusTag(if (state.logging) "Logging…" else "Idle", if (state.logging) EvGreen else Muted)
        }
        state.lastLog?.let { Hint(it.absolutePath) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DialButton("Start", viewModel::startLogging, Modifier.weight(1f), enabled = !state.logging && state.connectedName != null, main = !state.logging)
            DialButton("Stop", viewModel::stopLogging, Modifier.weight(1f), enabled = state.logging, main = state.logging)
            DialButton("Share", {
                viewModel.shareLogIntent()?.let { context.startActivity(Intent.createChooser(it, "Share file")) }
            }, Modifier.weight(1f), enabled = state.lastLog != null)
        }
    }
    if (state.connectedName == null) Hint("Connect to a car first.")
    SectionTitle("Fuel")
    DialButton("Export yearly fuel CSV", {
        context.share(viewModel, viewModel.exportYearlyFuel(), "text/csv", "Share yearly fuel CSV")
    }, Modifier.fillMaxWidth())
}
