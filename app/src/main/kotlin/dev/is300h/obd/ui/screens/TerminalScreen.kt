package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun TerminalScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var input by remember { mutableStateOf("010C") }
    Column(Modifier.fillMaxSize()) {
        Text("Raw ELM327 terminal. Only AT commands and read services 01/02/03/05/06/07/09/0A/13/21/22 are allowed.")
        LazyColumn(Modifier.weight(1f)) {
            items(state.terminal) { line -> Text(line, style = MaterialTheme.typography.bodySmall) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("Command") })
            Button(onClick = { viewModel.sendTerminal(input) }) { Text("Send") }
        }
    }
}
