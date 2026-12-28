package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.elm.NumberInput
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.ui.EngineSoundPanel
import dev.is300h.obd.ui.NumberField
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun SettingsScreen(state: ObdUiState, viewModel: ObdViewModel) {
    var price by remember { mutableStateOf(state.fuelSettings.pricePerLiterIls.toString()) }
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Settings", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Open on the dial")
                Text("Off opens the app on these classic screens.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = state.lfaCluster, onCheckedChange = viewModel::setLfaCluster)
        }
        EngineSoundPanel(state, viewModel)
        Text(FuelSettings.PLACEHOLDER_LABEL)
        if (state.fuelSettings.priceIsPlaceholder) {
            Text("Current value is still the editable placeholder, not a live official 95-octane price.")
        }
        NumberField(price, { price = it }, "Fuel price ₪ / L")
        val newPrice = NumberInput.positive(price)
        Button(onClick = { newPrice?.let(viewModel::saveFuelPrice) }, enabled = newPrice != null) { Text("Save price") }
        Text("Auto-start uses a connectedDevice foreground service and a notification while a trip is logged.")
        Text("Reverse-beep and cooling-fan force are write/customization commands on some Torque lists. This app stays read-only and does not send them.")
    }
}
