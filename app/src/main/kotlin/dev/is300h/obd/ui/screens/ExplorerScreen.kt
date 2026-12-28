package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.share

@Composable
internal fun ExplorerScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var header by rememberSaveable { mutableStateOf("7E2") }
    var request by rememberSaveable { mutableStateOf("2181") }
    var scanTo by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("pressed brake") }
    val context = LocalContext.current
    // One list, so the controls scroll away and the samples stay reachable on a low screen.
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text("CAN / PID explorer (read-only)", style = MaterialTheme.typography.titleMedium)
            Text(state.explorerMessage, color = MaterialTheme.colorScheme.tertiary)
            Text("Blocked: 2E, 2F, 31, 3B, 3D, 10 programming, 27 security, 14/04 clear.", style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(header, { header = it }, label = { Text("Header") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(request, { request = it }, label = { Text("Request") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(scanTo, { scanTo = it }, label = { Text("Scan to") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { viewModel.startExplorer(header, request, scanTo.ifBlank { null }) }, enabled = state.connectedName != null && !state.explorerRunning) { Text("Poll") }
                Button(onClick = viewModel::stopExplorer, enabled = state.explorerRunning) { Text("Stop") }
                Button(onClick = {
                    val file = viewModel.exportExplorer()
                    context.share(viewModel, file, "text/csv", "Share explorer CSV")
                }, enabled = state.explorerSamples.isNotEmpty()) { Text("Export") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(note, { note = it }, label = { Text("Annotation") }, modifier = Modifier.weight(1f), singleLine = true)
                Button(onClick = { viewModel.annotateExplorer(note) }) { Text("Tag") }
            }
            if (state.explorerChanges.isNotEmpty()) {
                Text("Changing bytes: ${state.explorerChanges.joinToString()}")
            }
        }
        items(state.explorerSamples.reversed()) { s ->
            Text("${s.request} ${s.payloadHex} ${s.annotation}", style = MaterialTheme.typography.bodySmall)
        }
    }
}
