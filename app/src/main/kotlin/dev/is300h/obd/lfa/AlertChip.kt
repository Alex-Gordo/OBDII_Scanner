package dev.is300h.obd.lfa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Counts the active alerts and opens them. With no alert the dial stays clean. */
@Composable
internal fun AlertChip(alerts: Int, modifier: Modifier, onClick: () -> Unit) {
    if (alerts == 0) return
    Row(
        modifier.heightIn(min = 48.dp).widthIn(min = 48.dp).clip(CircleShape).clickable(onClick = onClick)
            .semantics { contentDescription = if (alerts == 1) "1 alert" else "$alerts alerts" }.padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        LfaGlyph(LfaIcon.ALERT, Amber, size = 22.dp)
        Text("$alerts", color = Amber, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
