package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton

@Composable
internal fun TerminalScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var input by rememberSaveable { mutableStateOf("010C") }
    Column(Modifier.fillMaxSize()) {
        // The newest line stays in view, next to the command field. The introduction scrolls
        // with the lines, because on a low screen the keyboard leaves room for the field only.
        LazyColumn(Modifier.weight(1f), reverseLayout = true) {
            items(state.terminal.asReversed()) { line -> Text(line, color = if (line.startsWith(">")) Ice else Muted, fontSize = 13.sp, fontFamily = FontFamily.Monospace) }
            item {
                Column {
                    Text("Raw ELM327 terminal. Only AT commands and read services 01/02/03/05/06/07/09/0A/13/21/22 are allowed.")
                    if (state.connectedName == null) Text("Connect to a car first.")
                }
            }
        }
        Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("Command") })
            DialButton("Send", { viewModel.sendTerminal(input) }, enabled = state.connectedName != null, main = true)
        }
    }
}
