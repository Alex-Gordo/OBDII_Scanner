package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.AppScreen

@Composable
internal fun MoreScreen(onTool: (AppScreen) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tools", style = MaterialTheme.typography.titleMedium)
        listOf(
            AppScreen.SENSORS to "All sensors",
            AppScreen.STATS to "Statistics",
            AppScreen.FAULTS to "Why is the light on?",
            AppScreen.SELFTESTS to "Early engine warnings",
            AppScreen.BATTERY12V to "12 V battery",
            AppScreen.HEALTH to "Battery health test",
            AppScreen.HYBRIDTEST to "Hybrid sensor test",
            AppScreen.USEDCAR to "Used-car check",
            AppScreen.EXPLORER to "CAN / PID explorer",
            AppScreen.ALERTS to "Alerts and thresholds",
            AppScreen.TERMINAL to "Raw terminal",
            AppScreen.LOG to "CSV session log",
            AppScreen.SETTINGS to "Settings (engine sound, fuel price)",
            AppScreen.AUDIO to "Car audio tuning",
        ).forEach { (screen, label) ->
            Button(onClick = { onTool(screen) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}
