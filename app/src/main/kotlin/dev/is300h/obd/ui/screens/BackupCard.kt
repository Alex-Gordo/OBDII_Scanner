package dev.is300h.obd.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.canRestore
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import java.time.LocalDate

/** Saves everything worth keeping to a file of the user, and brings it back. */
@Composable
internal fun BackupCard(state: ObdUiState, viewModel: ObdViewModel) {
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { it?.let(viewModel.backup::save) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(viewModel.backup::restore) }
    SectionTitle("Backup")
    PanelCard {
        Text("One file with your trips, battery tests, 12 V readings, sound measurements, and settings. Uninstalling the app deletes them here. The file stays, and brings them back.", color = Silver)
        DialButton("Save a backup", { save.launch("obdii-backup-${LocalDate.now()}.txt") }, Modifier.fillMaxWidth(), main = true)
        // Drive and mail apps give a text file other types, so any file can be picked.
        DialButton("Restore a backup", { open.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth(), enabled = state.canRestore)
        if (!state.canRestore) Hint("To restore, disconnect the adapter first.")
        state.backupNote?.let { Text(it, Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
        Hint("Restoring adds the trips and tests that are missing here and deletes none. Your settings change to those in the file. The adapter, auto-start, a trip that is still running, and recordings are not in it. Anyone who has the file can read when and how far you drove. It holds no location.")
    }
}
