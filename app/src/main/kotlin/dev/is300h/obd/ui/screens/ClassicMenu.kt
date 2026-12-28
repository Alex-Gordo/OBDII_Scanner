package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Line
import dev.is300h.obd.lfa.PanelTab
import dev.is300h.obd.lfa.TabHeight
import dev.is300h.obd.ui.AppScreen

/** The pages with a tab, after the dial itself. No screen stands for the dial. */
private val Tabs = listOf(AppScreen.OVERVIEW to "Hybrid", AppScreen.HYBRID to "Battery", AppScreen.TRIP to "Trip", AppScreen.MORE to "Tools")

private fun isOpen(tab: AppScreen, screen: AppScreen?) = screen == tab || (tab == AppScreen.MORE && screen?.isTool == true)

@Composable
private fun TabRow(screen: AppScreen?, onDial: () -> Unit, onScreen: (AppScreen) -> Unit, modifier: Modifier, sideways: Boolean) {
    PanelTab(LfaIcon.GAUGE, "Dial", screen == null, modifier, sideways = sideways, onClick = onDial)
    Tabs.forEach { (tab, label) -> PanelTab(tab.icon, label, isOpen(tab, screen), modifier, sideways = sideways) { onScreen(tab) } }
}

/** The tabs at the foot of the pages, like those of the dial's menu. */
@Composable
internal fun ClassicTabs(screen: AppScreen?, onDial: () -> Unit, onScreen: (AppScreen) -> Unit) = Row(
    Modifier.fillMaxWidth().height(TabHeight).drawBehind { drawLine(Line, Offset.Zero, Offset(size.width, 0f), 1.dp.toPx()) },
) { TabRow(screen, onDial, onScreen, Modifier.weight(1f).fillMaxHeight(), sideways = false) }

/** The same tabs down the left side, where a phone on its side has room. */
@Composable
internal fun ClassicRail(screen: AppScreen?, onDial: () -> Unit, onScreen: (AppScreen) -> Unit) = Column(
    Modifier.fillMaxHeight().width(76.dp).drawBehind { drawRail() },
) { TabRow(screen, onDial, onScreen, Modifier.fillMaxWidth().weight(1f), sideways = true) }

private fun DrawScope.drawRail() {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF13181D), Color(0xFF0A0D11))))
    val rim = Brush.verticalGradient(listOf(Color(0xFF2B3138), Color(0xFF8B949C), Color(0xFF2B3138)))
    drawLine(rim, Offset(size.width, 0f), Offset(size.width, size.height), 1.5.dp.toPx())
}
