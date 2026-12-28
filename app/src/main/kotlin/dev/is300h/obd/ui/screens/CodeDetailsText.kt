package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import dev.is300h.obd.alerts.CodeDetails
import dev.is300h.obd.alerts.CodeLibrary

/** The general description of a code: causes and signs first, the long text only on request. */
@Composable
internal fun CodeDetailsText(details: CodeDetails) {
    var open by rememberSaveable(details.title) { mutableStateOf(false) }
    val small = MaterialTheme.typography.bodySmall
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (details.causes.isNotEmpty()) {
            Text("Likely causes", style = MaterialTheme.typography.titleSmall)
            details.causes.groupBy { it.likelihood }.forEach { (likelihood, causes) ->
                Text(likelihood, style = small)
                causes.forEach { Text("• ${it.text}") }
            }
        }
        if (details.symptoms.isNotEmpty()) {
            Text("What you may notice", style = MaterialTheme.typography.titleSmall)
            details.symptoms.forEach { Text("• $it") }
        }
        TextButton(onClick = { open = !open }) { Text(if (open) "Show less" else "More about this code") }
        if (open) {
            Text("Standard name: ${details.title}", style = small)
            Text(details.description)
        }
        Text(CodeLibrary.NOTE, style = small)
    }
}
