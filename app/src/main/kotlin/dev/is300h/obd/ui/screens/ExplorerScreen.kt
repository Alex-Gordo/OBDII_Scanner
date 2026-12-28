package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.share

@Composable
internal fun ExplorerScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var header by rememberSaveable { mutableStateOf("7E2") }
    var request by rememberSaveable { mutableStateOf("2181") }
    var scanTo by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("pressed brake") }
    val context = LocalContext.current
    // One list, so the controls scroll away and the samples stay reachable on a low screen.
    LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(state.explorerMessage, color = Amber)
            Hint("Blocked: 2E, 2F, 31, 3B, 3D, 10 programming, 27 security, 14/04 clear.")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(header, { header = it }, label = { Text("Header") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(request, { request = it }, label = { Text("Request") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(scanTo, { scanTo = it }, label = { Text("Scan to") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DialButton("Poll", main = true, modifier = Modifier.weight(1f), onClick = { viewModel.startExplorer(header, request, scanTo.ifBlank { null }) }, enabled = state.connectedName != null && !state.explorerRunning)
                DialButton("Stop", viewModel::stopExplorer, Modifier.weight(1f), enabled = state.explorerRunning)
                DialButton("Export", {
                    val file = viewModel.exportExplorer()
                    context.share(viewModel, file, "text/csv", "Share explorer CSV")
                }, Modifier.weight(1f), enabled = state.explorerSamples.isNotEmpty())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(note, { note = it }, label = { Text("Annotation") }, modifier = Modifier.weight(1f), singleLine = true)
                DialButton("Tag", { viewModel.annotateExplorer(note) })
            }
            if (state.explorerChanges.isNotEmpty()) {
                Text("Changing bytes: ${state.explorerChanges.joinToString()}")
            }
        } }
        items(state.explorerSamples.reversed()) { s ->
            Hint("${s.request} ${s.payloadHex} ${s.annotation}")
        }
    }
}
