package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import dev.is300h.obd.elm.NumberInput
import dev.is300h.obd.fuel.FuelSettings
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.ui.EngineSoundPanel
import dev.is300h.obd.ui.NumberField
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.SwitchRow
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle

@Composable
internal fun SettingsScreen(state: ObdUiState, viewModel: ObdViewModel) = Page {
    SectionTitle("The dial")
    PanelCard {
        Choices(listOf(false to "Normal", true to "Sport"), state.lfaSport, viewModel::setLfaSport)
        Hint("Sport turns the colours of the dial hot earlier.")
        SwitchRow("Keep the screen on", state.keepScreenOn, viewModel::setKeepScreenOn, note = "While the dial shows a car that is on.")
        SwitchRow("Open on the dial", state.lfaCluster, viewModel::setLfaCluster, note = "Off opens the app on the first page with your car's readings.")
    }
    EngineSoundPanel(state, viewModel)
    SectionTitle("Fuel price")
    FuelPrice(state, viewModel)
    BackupCard(state, viewModel)
    SectionTitle("Good to know")
    Hint("While an adapter is connected, a notification shows that the trip is recorded, also with the screen off. If the connection drops, the app tries to get it back for 15 minutes.")
    Hint("Reverse-beep and cooling-fan force are write/customization commands on some Torque lists. This app stays read-only and does not send them.")
}

@Composable
private fun FuelPrice(state: ObdUiState, viewModel: ObdViewModel) = PanelCard {
    // A restored backup can change the price while this page is open.
    var price by rememberSaveable(state.fuelSettings.pricePerLiterIls) { mutableStateOf(state.fuelSettings.pricePerLiterIls.toString()) }
    NumberField(price, { price = it }, "Fuel price ₪ / L")
    val newPrice = NumberInput.positive(price)
    DialButton("Save price", { newPrice?.let(viewModel::saveFuelPrice) }, Modifier.fillMaxWidth(), enabled = newPrice != null)
    if (state.fuelSettings.priceIsPlaceholder) {
        Text("Current value is still the editable placeholder, not a live official 95-octane price.", color = Amber, fontSize = 13.sp)
    }
    Hint(FuelSettings.PLACEHOLDER_LABEL)
}
