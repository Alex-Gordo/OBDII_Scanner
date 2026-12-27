package dev.is300h.obd.lfa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal val TabHeight = 56.dp

/** Portrait menu: the page on top, and one slim row of tabs in reach of the thumb. */
@Composable
internal fun MenuTabs(reading: ClusterReading, menu: ClusterMenu, sport: Boolean, actions: ClusterActions, modifier: Modifier) {
    Column(modifier.drawBehind { drawPanel(landscape = false) }) {
        // A new page starts at its top.
        key(menu) {
            Box(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 10.dp)) {
                MenuBody(reading, menu, sport, actions, portrait = true)
            }
        }
        Row(Modifier.fillMaxWidth().height(TabHeight).drawBehind { drawLine(Line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }) {
            ClusterMenu.entries.forEach { item ->
                Tab(item, item == menu, if (item == ClusterMenu.ALERTS) reading.activeAlerts.size else 0, Modifier.weight(1f)) {
                    actions.onMenu?.invoke(item)
                }
            }
        }
    }
}

@Composable
private fun Tab(item: ClusterMenu, open: Boolean, badge: Int, modifier: Modifier, onClick: () -> Unit) {
    val tint = if (open) Silver else Muted
    val label = with(LocalDensity.current) { gaugeText(10.5f) }
    Column(
        modifier.fillMaxHeight()
            .semantics { selected = open }
            .drawBehind { if (open) drawRect(Ice, size = Size(size.width, 2.dp.toPx())) }
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box {
            LfaGlyph(menuIcon(item), tint, size = 22.dp)
            if (badge > 0) {
                val corner = Modifier.align(Alignment.TopEnd).offset(x = 11.dp, y = (-5).dp)
                Text("$badge", color = Amber, fontSize = label, fontWeight = FontWeight.Bold, modifier = corner)
            }
        }
        Text(if (item == ClusterMenu.DASHBOARD) "Dial" else item.title, color = tint, fontSize = label, maxLines = 1, softWrap = false)
    }
}
