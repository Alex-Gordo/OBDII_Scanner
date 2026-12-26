package dev.is300h.obd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun EngineSoundPanel(
    state: ObdUiState,
    viewModel: ObdViewModel,
    dark: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val label = if (dark) Color(0xFFE6EDF2) else MaterialTheme.colorScheme.onSurface
    val muted = if (dark) Color(0xFF9AA7B2) else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier
            .fillMaxWidth()
            .then(if (dark) Modifier.background(Color(0xE6080B10)).padding(12.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text("V10 engine sound", color = label, style = MaterialTheme.typography.titleSmall)
        Text(
            "Procedural sound that follows engine RPM. Off by default. Silent in EV unless virtual engine is on. Not a recording of the LFA.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToggleRow("Engine sound", state.engineSound, label, viewModel::setEngineSound)
        Text("Volume", color = muted, style = MaterialTheme.typography.bodySmall)
        Slider(
            value = state.engineVolume,
            onValueChange = viewModel::setEngineVolume,
            valueRange = 0f..1f,
        )
        Button(onClick = viewModel::startEngineDemoRev, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.engineDemoRpm != null) "Demo rev running" else "Demo rev")
        }
        ToggleRow("Parked only", state.engineParkedOnly, label, viewModel::setEngineParkedOnly)
        Text(
            "Parked only mutes the sound whenever speed is above zero, so it does not distract while driving.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToggleRow("Play while driving", state.engineAllowDriving, label, viewModel::setEngineAllowDriving)
        Text(
            "Opt in only if a passenger is not relying on you to watch the road. Parked only still wins unless this is on.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        ToggleRow("Virtual engine", state.engineVirtual, label, viewModel::setEngineVirtual)
        Text(
            "When the real engine is off, map speed and pack power to a synthetic RPM. Leave this off to stay silent in EV.",
            color = muted,
            style = MaterialTheme.typography.bodySmall,
        )
        if (state.engineSoundMutedMoving) {
            Text("Muted while moving. Turn on Play while driving to hear it on the road.", color = muted)
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, color: Color, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, color = color, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
