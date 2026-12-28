package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.kit.ListRow
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.SectionTitle

private val Groups = listOf(
    "Check the car" to listOf(
        AppScreen.FAULTS to "Codes in plain words, and what to do",
        AppScreen.SENSORS to "Every value, coloured where a limit is known",
        AppScreen.HEALTH to "A guided test that scores the hybrid battery",
        AppScreen.BATTERY12V to "The small battery at rest, and its trend",
        AppScreen.SELFTESTS to "Misfires and self-tests, before the light comes on",
        AppScreen.USEDCAR to "One report before you buy",
        AppScreen.CARTEST to "Records what your car answers during one drive",
    ),
    "Driving" to listOf(
        AppScreen.STATS to "Totals, records and facts from your trips",
        AppScreen.AUDIO to "Measures the speakers and suggests settings",
    ),
    "This app" to listOf(
        AppScreen.SETTINGS to "Engine sound, fuel price, start screen",
        AppScreen.ALERTS to "When the app warns you",
    ),
    "For experts" to listOf(
        AppScreen.EXPLORER to "Watch the raw bytes of one request",
        AppScreen.TERMINAL to "Type commands to the adapter, read-only",
        AppScreen.LOG to "Record the session to a file",
    ),
)

/** Every tool with its purpose, in groups. */
@Composable
internal fun MoreScreen(onTool: (AppScreen) -> Unit) = Page {
    val columns = if (LocalConfiguration.current.screenWidthDp >= 720) 2 else 1
    Groups.forEach { (group, tools) ->
        Column {
            SectionTitle(group)
            tools.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    row.forEach { (tool, note) -> ListRow(tool.icon, tool.title, note, Modifier.weight(1f)) { onTool(tool) } }
                    if (row.size < columns) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
