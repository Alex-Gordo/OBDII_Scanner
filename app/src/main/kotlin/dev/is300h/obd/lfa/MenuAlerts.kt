package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun AlertList(active: List<ClusterAlert>) {
    if (active.isEmpty()) Text("No active alerts", color = Silver, fontSize = 15.sp)
    active.forEach { alert ->
        Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
            Text(
                alert.severity,
                color = if (alert.severity == "HIGH") Hot else Amber,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.width(56.dp).padding(top = 2.dp),
            )
            Column(Modifier.weight(1f)) {
                Text(alert.title, color = Color.White, fontSize = 15.sp)
                Text(alert.detail, color = Muted, fontSize = 13.sp)
            }
        }
    }
}
