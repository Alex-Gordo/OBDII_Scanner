package dev.is300h.obd.ui.kit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Line
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver

/** A row that opens something: what it is, and in a few words what it does. */
@Composable
internal fun ListRow(icon: LfaIcon, title: String, note: String, modifier: Modifier = Modifier, onClick: () -> Unit) = Row(
    modifier.fillMaxWidth().heightIn(min = 56.dp)
        .drawBehind { drawLine(Line, Offset(36.dp.toPx(), size.height), Offset(size.width, size.height), 1.dp.toPx()) }
        .clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
    horizontalArrangement = Arrangement.spacedBy(14.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    LfaGlyph(icon, Ice, size = 22.dp)
    Column(Modifier.weight(1f)) {
        Text(title, color = Silver, fontSize = 16.sp, lineHeight = 20.sp)
        Text(note, color = Muted, fontSize = 13.sp, lineHeight = 17.sp)
    }
    Text("›", color = Muted, fontSize = 20.sp)
}
