package dev.is300h.obd.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Silver

/** A tile that opens a tool. Two stand side by side on a phone. */
@Composable
internal fun ToolTile(icon: LfaIcon, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.heightIn(min = 54.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF20262D), Color(0xFF14191E)))).border(1.dp, Color(0xFF2F373F), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LfaGlyph(icon, Ice, size = 24.dp)
        Text(title, color = Silver, fontSize = 15.sp, lineHeight = 18.sp)
    }
}
