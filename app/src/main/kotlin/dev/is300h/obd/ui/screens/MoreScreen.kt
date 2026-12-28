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
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun MoreScreen(viewModel: ObdViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
        Text("Tools", style = MaterialTheme.typography.titleMedium)
        listOf(
            AppScreen.FAULTS to "Why is the light on?",
            AppScreen.SELFTESTS to "Early engine warnings",
            AppScreen.BATTERY12V to "12 V battery",
            AppScreen.HEALTH to "Battery health test",
            AppScreen.USEDCAR to "Used-car check",
            AppScreen.EXPLORER to "CAN / PID explorer",
            AppScreen.ALERTS to "Alerts",
            AppScreen.TERMINAL to "Raw terminal",
            AppScreen.LOG to "CSV session log",
            AppScreen.SETTINGS to "Settings (fuel price, thresholds)",
            AppScreen.AUDIO to "Car audio tuning",
        ).forEach { (screen, label) ->
            Button(onClick = { viewModel.setScreen(screen) }, modifier = Modifier.fillMaxWidth()) { Text(label) }
        }
    }
}
