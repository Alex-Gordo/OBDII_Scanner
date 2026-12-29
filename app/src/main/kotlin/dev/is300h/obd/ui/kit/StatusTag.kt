package dev.is300h.obd.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A verdict in one or two words. The word is always there, for those who cannot tell the colours apart. */
@Composable
internal fun StatusTag(text: String, tint: Color) {
    val shape = RoundedCornerShape(4.dp)
    Text(
        text,
        color = tint, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
        modifier = Modifier.background(Color(0xFF0A0D11), shape).border(1.dp, tint.copy(alpha = 0.55f), shape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
    )
}

/** As high as a [StatusTag] but without width. A verdict comes and goes with its value, and the row must not change its height. */
@Composable
internal fun NoTag() = Box(Modifier.width(0.dp).alpha(0f).clearAndSetSemantics {}) { StatusTag(" ", Color.Transparent) }
