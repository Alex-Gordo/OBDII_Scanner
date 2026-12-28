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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.alerts.DtcGuide
import dev.is300h.obd.faults.Fault
import dev.is300h.obd.faults.FreezeFrame

/** One code: how sure the car is, what it means, what to do, and the readings from that moment. */
@Composable
internal fun FaultCard(fault: Fault, frames: List<FreezeFrame>) {
    val advice = remember(fault.code) { DtcGuide.explain(fault.code) }
    val details = remember(fault.code) { CodeLibrary.find(fault.code) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${fault.code} · ${fault.status.title}", style = MaterialTheme.typography.titleMedium)
            Text(advice.meaning)
            Text(fault.status.meaning, style = MaterialTheme.typography.bodySmall)
            Text("What to do", style = MaterialTheme.typography.titleSmall)
            Text(advice.action)
            details?.let { CodeDetailsText(it) }
            frames.forEach { FrameValues(it) }
        }
    }
}

@Composable
internal fun FrameValues(frame: FreezeFrame) {
    Text("When ${frame.code} was stored", style = MaterialTheme.typography.titleSmall)
    val readings = frame.readings()
    if (readings.isEmpty()) Text("The car saved no readings.") else ValueRows(readings)
}

@Composable
internal fun ValueRows(rows: List<Pair<String, String>>) = rows.forEach { (label, value) ->
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f))
        Text(value)
    }
}
