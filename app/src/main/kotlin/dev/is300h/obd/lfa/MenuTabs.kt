package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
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
                val badge = if (item == ClusterMenu.ALERTS) reading.activeAlerts.size else 0
                val label = if (item == ClusterMenu.DASHBOARD) "Dial" else item.title
                PanelTab(menuIcon(item), label, item == menu, Modifier.weight(1f).fillMaxHeight(), badge) { actions.onMenu?.invoke(item) }
            }
        }
    }
}
