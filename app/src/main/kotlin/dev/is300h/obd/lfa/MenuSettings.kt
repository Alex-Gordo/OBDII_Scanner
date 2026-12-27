package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SettingsControls(reading: ClusterReading, sport: Boolean, portrait: Boolean, actions: ClusterActions) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FaceChoice("Normal", !sport, Modifier.weight(1f)) { actions.onSport?.invoke(false) }
        FaceChoice("Sport", sport, Modifier.weight(1f)) { actions.onSport?.invoke(true) }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { actions.onClassic?.invoke() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Switch to classic UI", color = Silver, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("→", color = Muted, fontSize = 18.sp)
    }
    // The landscape list has its own connection row.
    if (portrait) ConnectionRow(reading, actions, inset = 0.dp)
    actions.settingsExtra?.invoke()
}

@Composable
private fun FaceChoice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) Color.White else Color(0xFF252B32))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = if (selected) Color(0xFF0B0E12) else Silver, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}
