package dev.is300h.obd.lfa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtMost
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val RowHeight = 48.dp

internal val Line = Color(0xFF262C33)

@Composable
internal fun MenuRow(icon: LfaIcon, title: String, value: String, open: Boolean, inset: Dp = 20.dp, onClick: () -> Unit) {
    val tint = if (open) Color.White else Color(0xFFA3ABB3)
    Row(
        Modifier
            .fillMaxWidth()
            .height(RowHeight)
            .drawBehind {
                if (open) {
                    drawRect(Brush.horizontalGradient(listOf(Color(0xFF353B42), Color(0xFF1B2026), Color(0x0013181E))))
                    drawRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFB9C0C7))), size = Size(4.dp.toPx(), size.height))
                } else {
                    val y = size.height - 1f
                    drawLine(Line, Offset(inset.toPx(), y), Offset(size.width - 12.dp.toPx(), y), 1.dp.toPx())
                }
            }
            .clickable(onClick = onClick)
            .padding(start = inset, end = 16.dp.coerceAtMost(inset)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LfaGlyph(icon, tint, size = 22.dp)
        Spacer(Modifier.width(14.dp))
        Text(title, color = tint, fontSize = 17.sp, maxLines = 1, modifier = Modifier.weight(1f))
        Text(value, color = if (open) Color.White else Muted, fontSize = 14.sp, maxLines = 1)
    }
}
