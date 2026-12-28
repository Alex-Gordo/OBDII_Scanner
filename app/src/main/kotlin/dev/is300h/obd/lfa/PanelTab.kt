package dev.is300h.obd.lfa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal val TabHeight = 56.dp

/** One tab: an icon over its name, with an ice-blue mark at the edge when it is open. */
@Composable
internal fun PanelTab(icon: LfaIcon, label: String, open: Boolean, modifier: Modifier, badge: Int = 0, sideways: Boolean = false, onClick: () -> Unit) {
    val tint = if (open) Silver else Muted
    val size = with(LocalDensity.current) { gaugeText(10.5f) }
    Column(
        modifier
            .semantics { selected = open }
            .drawBehind {
                val mark = 2.dp.toPx()
                if (open) drawRect(Ice, size = if (sideways) Size(mark, this.size.height) else Size(this.size.width, mark))
            }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box {
            LfaGlyph(icon, tint, size = 22.dp)
            if (badge > 0) {
                val corner = Modifier.align(Alignment.TopEnd).offset(x = 11.dp, y = (-5).dp)
                Text("$badge", color = Amber, fontSize = size, fontWeight = FontWeight.Bold, modifier = corner)
            }
        }
        Text(label, color = tint, fontSize = size, maxLines = 1, softWrap = false)
    }
}
