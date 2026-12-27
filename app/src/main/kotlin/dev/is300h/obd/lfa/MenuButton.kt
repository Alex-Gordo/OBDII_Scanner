package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import kotlin.math.min

/** Opens the menu, and counts the active alerts. */
@Composable
internal fun MenuButton(alerts: Int, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(Color(0xFF12171C))
            .border(1.dp, Color(0xFF343C44), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LfaGlyph(LfaIcon.MENU, Silver, size = 20.dp)
        Text("Menu", color = Silver, fontSize = 15.sp)
        if (alerts > 0) {
            LfaGlyph(LfaIcon.ALERT, Amber, size = 17.dp)
            Text(alerts.toString(), color = Amber, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
