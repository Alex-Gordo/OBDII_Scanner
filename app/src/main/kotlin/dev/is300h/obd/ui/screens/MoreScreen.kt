package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.ui.kit.ToolTile

private val Groups = listOf(
    "Check the car" to listOf(
        AppScreen.FAULTS, AppScreen.SENSORS, AppScreen.HEALTH, AppScreen.BATTERY12V,
        AppScreen.SELFTESTS, AppScreen.USEDCAR, AppScreen.CARTEST,
    ),
    "Driving and this app" to listOf(AppScreen.STATS, AppScreen.AUDIO, AppScreen.ALERTS, AppScreen.SETTINGS),
    "For experts" to listOf(AppScreen.EXPLORER, AppScreen.TERMINAL, AppScreen.LOG),
)

/** Every tool on one page, in groups. */
@Composable
internal fun MoreScreen(onTool: (AppScreen) -> Unit) = Page {
    val columns = if (LocalConfiguration.current.screenWidthDp >= 720) 4 else 2
    Groups.forEach { (group, tools) ->
        SectionTitle(group)
        tools.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { tool -> ToolTile(tool.icon, tool.title, Modifier.weight(1f).fillMaxHeight()) { onTool(tool) } }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
