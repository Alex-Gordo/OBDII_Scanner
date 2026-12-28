package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.Line
import dev.is300h.obd.lfa.PanelTab
import dev.is300h.obd.lfa.TabHeight
import dev.is300h.obd.ui.AppScreen

private val Tabs = listOf(
    AppScreen.CONNECT to "Connect",
    AppScreen.DASHBOARD to "Live",
    AppScreen.OVERVIEW to "Hybrid",
    AppScreen.HYBRID to "Battery",
    AppScreen.TRIP to "Trip",
    AppScreen.MORE to "Tools",
)

private fun isOpen(tab: AppScreen, screen: AppScreen) = screen == tab || (tab == AppScreen.MORE && screen.isTool)

/** The tabs at the foot of the pages, like those of the dial's menu. */
@Composable
internal fun ClassicTabs(screen: AppScreen, onScreen: (AppScreen) -> Unit) {
    Row(Modifier.fillMaxWidth().height(TabHeight).drawBehind { drawLine(Line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) }) {
        Tabs.forEach { (tab, label) ->
            PanelTab(tab.icon, label, isOpen(tab, screen), Modifier.weight(1f).fillMaxHeight()) { onScreen(tab) }
        }
    }
}

/** The same tabs down the left side, where a phone on its side has room. */
@Composable
internal fun ClassicRail(screen: AppScreen, onScreen: (AppScreen) -> Unit) {
    Column(
        Modifier.fillMaxHeight().width(76.dp).drawBehind { drawRail() }.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Tabs.forEach { (tab, label) ->
            PanelTab(tab.icon, label, isOpen(tab, screen), Modifier.fillMaxWidth().height(TabHeight), sideways = true) { onScreen(tab) }
        }
    }
}

private fun DrawScope.drawRail() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF13181D), Color(0xFF0A0D11))))
    val rim = Brush.verticalGradient(listOf(Color(0xFF2B3138), Color(0xFF8B949C), Color(0xFF2B3138)))
    drawLine(rim, Offset(size.width, 0f), Offset(size.width, size.height), 1.5.dp.toPx())
}
