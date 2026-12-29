package dev.is300h.obd.lfa

import androidx.compose.foundation.combinedClickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * A button that looks like the other readouts around the dial: an icon, a quiet [label], and a [value], without a box.
 * The finger still gets 48 dp. A screen reader says [name] when there is no label.
 */
@Composable
internal fun DialKey(
    icon: LfaIcon, name: String, label: String?, value: String, tint: Color,
    tapLabel: String, holdLabel: String? = null, onHold: (() -> Unit)? = null, onTap: () -> Unit,
) = Row(
    Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(10.dp))
        .combinedClickable(role = Role.Button, onClickLabel = tapLabel, onLongClickLabel = holdLabel, onLongClick = onHold, onClick = onTap)
        .padding(horizontal = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
) {
    LfaGlyph(icon, tint, if (label == null) Modifier.semantics { contentDescription = name } else Modifier, size = 17.dp)
    label?.let { Text(it, color = Muted, fontSize = 12.sp, maxLines = 1) }
    Text(value, color = if (tint == Muted) Silver else tint, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1)
}
