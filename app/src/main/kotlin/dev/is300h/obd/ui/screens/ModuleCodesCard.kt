package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.ModuleCodes

/** Codes of the brakes and airbags, which do not switch the engine light on. */
@Composable
internal fun ModuleCodesCard(report: FaultReport) {
    if (report.notParked) Text(ModuleCodes.MOVING)
    if (report.modules.isEmpty()) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Brakes and airbags", style = MaterialTheme.typography.titleMedium)
            report.modules.forEach { module ->
                ValueRows(listOf(module.module.title to module.summary))
                module.notes().forEach { Text(it.text, color = if (it.urgent) MaterialTheme.colorScheme.error else Color.Unspecified) }
            }
            Text(ModuleCodes.NOTE, style = MaterialTheme.typography.bodySmall)
        }
    }
}
