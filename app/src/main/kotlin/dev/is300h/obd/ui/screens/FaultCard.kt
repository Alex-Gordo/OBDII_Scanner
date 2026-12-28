package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.alerts.DtcGuide
import dev.is300h.obd.faults.Fault
import dev.is300h.obd.faults.FaultStatus
import dev.is300h.obd.faults.FreezeFrame
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Explanation
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.StatusTag

private val FaultStatus.tint: Color get() = when (this) {
    FaultStatus.CONFIRMED -> Hot
    FaultStatus.SUSPECTED, FaultStatus.HYBRID -> Amber
    FaultStatus.PERMANENT -> Silver
}

/** One code: how sure the car is, what it means, what to do, and the readings from that moment. */
@Composable
internal fun FaultCard(fault: Fault, frames: List<FreezeFrame>) = PanelCard {
    val advice = remember(fault.code) { DtcGuide.explain(fault.code) }
    val details = remember(fault.code) { CodeLibrary.find(fault.code) }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(fault.code, color = Color.White, fontSize = 24.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold)
        StatusTag(fault.status.title, fault.status.tint)
    }
    Text(advice.meaning, color = Silver, fontSize = 16.sp)
    Hint(fault.status.meaning)
    Explanation("What to do", advice.action)
    details?.let { CodeDetailsText(it) }
    frames.forEach { FrameValues(it) }
}

@Composable
internal fun FrameValues(frame: FreezeFrame) {
    Text("When ${frame.code} was stored", color = Muted, fontSize = 12.sp)
    val readings = frame.readings()
    if (readings.isEmpty()) Text("The car saved no readings.") else ValueRows(readings)
}

@Composable
internal fun ValueRows(rows: List<Pair<String, String>>) = rows.forEach { (label, value) ->
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(label, Modifier.weight(1f), color = Muted)
        Text(value, Modifier.weight(1.2f), color = Silver, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}
