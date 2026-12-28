package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.vehicle.VehicleProfiles

@Composable
internal fun ConnectScreen(state: ObdUiState, viewModel: ObdViewModel, onConnectedHint: () -> Unit) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Vehicle profile", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VehicleProfiles.ALL.forEach { profile ->
                FilterChip(
                    selected = state.profile.id == profile.id,
                    onClick = { viewModel.setProfile(profile) },
                    label = { Text(profile.displayName) },
                )
            }
        }
        Text(state.profile.summary, style = MaterialTheme.typography.bodySmall)
        state.profile.notes.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
        if (state.profile.hasCentralGateway) {
            Text(
                "This profile expects a possible Central Gateway on the OBD port. Missing PIDs show as no response.",
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Auto-start trip log")
            Switch(checked = state.autoStart, onCheckedChange = {
                viewModel.setAutoStart(it)
                if (it) onConnectedHint()
            })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Open on the dial")
            Switch(checked = state.lfaCluster, onCheckedChange = viewModel::setLfaCluster)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::startScan) { Text("Scan") }
            Button(onClick = viewModel::stopScan) { Text("Stop") }
            Button(onClick = viewModel::connectMock) { Text("Demo adapter") }
        }
        Text("Bluetooth 12+: grant Scan, Connect, and Notifications. Classic Veepeak pairing PIN is usually 1234.")
        state.devices.forEach { DeviceCard(it, viewModel, onConnectedHint) }
        if (state.devices.isEmpty()) Text("No adapters yet. Demo adapter works without hardware.")
        if (state.devices.any { it.kind == TransportKind.CLASSIC_SPP && !it.bonded }) {
            Text("Pair Classic adapters in Android Bluetooth settings before connecting.")
        }
    }
}

@Composable
private fun DeviceCard(device: DiscoveredDevice, viewModel: ObdViewModel, onConnectedHint: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f)) {
                Text(device.name)
                Text(
                    "${device.kind} ${device.address ?: ""} ${if (device.likelyObd) "· likely OBD" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            Button(onClick = {
                viewModel.connectDevice(device)
                onConnectedHint()
            }) { Text("Connect") }
        }
    }
}
