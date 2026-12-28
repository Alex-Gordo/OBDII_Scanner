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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Silver

private val Shape = RoundedCornerShape(10.dp)
private val Off = Color(0xFF7C858E)

/** A button in the style of the dial's own. The one thing to do on a page is [main], and glows ice blue. */
@Composable
internal fun DialButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    main: Boolean = false,
    icon: LfaIcon? = null,
) {
    val fill = when {
        !enabled -> listOf(Color(0xFF12161A), Color(0xFF12161A))
        main -> listOf(Color(0xFF1B4C64), Color(0xFF0D2634))
        else -> listOf(Color(0xFF2B3138), Color(0xFF1A1F25))
    }
    val edge = if (!enabled) Color(0xFF262C33) else if (main) Ice.copy(alpha = 0.75f) else Color(0xFF454E57)
    val tint = if (!enabled) Off else if (main) Color.White else Silver
    Row(
        modifier.heightIn(min = 48.dp).clip(Shape).background(Brush.verticalGradient(fill)).border(1.dp, edge, Shape)
            .clickable(enabled, role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon?.let { LfaGlyph(it, if (main && enabled) Ice else tint, size = 20.dp) }
        Text(text, color = tint, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
    }
}
