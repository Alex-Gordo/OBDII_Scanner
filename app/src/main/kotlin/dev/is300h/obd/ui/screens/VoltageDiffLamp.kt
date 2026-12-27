package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.is300h.obd.pid.VoltageDiff

@Composable
internal fun VoltageDiffLamp(delta: Double?, diff: VoltageDiff.Result) {
    val band = VoltageDiff.bandFor(delta)
    val color = when (band) {
        VoltageDiff.Band.HEALTHY -> Color(0xFF2E7D32)
        VoltageDiff.Band.WATCH -> Color(0xFFF9A825)
        VoltageDiff.Band.HIGH -> Color(0xFFC62828)
        VoltageDiff.Band.UNKNOWN -> MaterialTheme.colorScheme.outline
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Voltage diff")
                Text(
                    "${delta?.let { "%.3f V".format(it) } ?: "—"} · ${VoltageDiff.label(band)}",
                    color = color,
                )
            }
            if (diff.mixedWidths) {
                Text(
                    "Mixed sense-block widths: pair Δ ${fmt(diff.pairDeltaV)}, raw Δ ${fmt(diff.rawDeltaV)}.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Text(VoltageDiff.GUIDANCE, style = MaterialTheme.typography.bodySmall)
        }
    }
}
