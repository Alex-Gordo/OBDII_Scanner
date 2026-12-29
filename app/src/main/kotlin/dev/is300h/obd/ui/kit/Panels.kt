package dev.is300h.obd.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Card
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver

/** A dark tile that groups what belongs together. */
@Composable
internal fun PanelCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Card).padding(horizontal = 12.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
    content = content,
)

/** The name of a group, in the quiet capitals of the dial's labels. */
@Composable
internal fun SectionTitle(text: String) = Text(
    text.uppercase(),
    color = Muted,
    fontSize = 12.sp,
    fontWeight = FontWeight.SemiBold,
    letterSpacing = 1.sp,
    modifier = Modifier.padding(top = 8.dp).semantics { heading() },
)

/** The answer of a page in one sentence, with a sign that shows how serious it is. A [live] one changes while driving and always has room for at least two lines. */
@Composable
internal fun Verdict(icon: LfaIcon, tint: Color, text: String, note: String? = null, live: Boolean = false) = PanelCard {
    Row(
        Modifier.heightIn(min = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LfaGlyph(icon, tint, size = 34.dp)
        Box(contentAlignment = Alignment.CenterStart) {
            // The most lines that it ever took stay free under a live one.
            var lines by remember { mutableIntStateOf(2) }
            if (live) VerdictText("\n".repeat(lines - 1), " ", Modifier.alpha(0f).clearAndSetSemantics {})
            VerdictText(text, note) { lines = maxOf(lines, it) }
        }
    }
}

@Composable
private fun VerdictText(text: String, note: String?, modifier: Modifier = Modifier, onLines: (Int) -> Unit = {}) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(text, color = Silver, fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, onTextLayout = { onLines(it.lineCount) })
        note?.let { Text(it, color = Muted, fontSize = 13.sp, lineHeight = 18.sp) }
    }
