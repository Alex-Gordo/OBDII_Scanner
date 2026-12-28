package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

@Composable
internal fun TripScreen(state: ObdUiState, viewModel: ObdViewModel, onStats: () -> Unit) {
    val live = state.tripLive
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Trip · EV-mode · fuel", style = MaterialTheme.typography.titleMedium)
        Button(onClick = onStats) { Text("Statistics") }
        Text("EV mode = RPM ≈ 0 while speed > 0. Regen uses community pack current/voltage and is unverified.")
        if (live != null) {
            Text("Distance ${"%.2f".format(live.distanceKm)} km")
            Text("EV time ${"%.1f".format(live.evTimePct)}% · EV distance ${"%.1f".format(live.evDistancePct)}%")
            Text(if (live.fuelKnown) "Fuel ${"%.3f".format(live.fuelLiters)} L (${live.fuelSource})" else "Fuel unknown: the car has not reported it")
            Text("Cost ${live.fuelCostIls?.let { "₪${"%.2f".format(it)}" } ?: "—"}")
            Text(live.regenNote)
            live.regenWh?.let { Text("Regen estimate ${"%.1f".format(it)} Wh") }
        } else {
            Text("Connect to start a trip.")
        }
        Text(viewModel.monthFuelText())
        Text("Weekly EV trend", style = MaterialTheme.typography.titleSmall)
        Text(viewModel.weeklyTrendText())
        state.trips.takeLast(8).reversed().forEach { t ->
            Text("${t.profileId}: ${"%.1f".format(t.distanceKm)} km · EV ${"%.0f".format(t.evDistancePct)}% · ${if (t.fuelKnown) t.fuelCostIls?.let { "₪%.2f".format(it) } ?: "—" else "fuel unknown"}")
        }
    }
}
