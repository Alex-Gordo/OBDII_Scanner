package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.connection.DiscoveredDevice
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Explained
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.SwitchRow
import dev.is300h.obd.ui.kit.Choices
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.PanelCard
import dev.is300h.obd.ui.kit.SectionTitle
import dev.is300h.obd.vehicle.VehicleProfile
import dev.is300h.obd.vehicle.VehicleProfiles

@Composable
internal fun ConnectScreen(state: ObdUiState, viewModel: ObdViewModel, onConnectedHint: () -> Unit) {
    val scan = rememberScanAction(viewModel)
    Page {
        SectionTitle("Adapter")
        CurrentLink(state, viewModel::disconnect)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.scanning) {
                DialButton("Stop scanning", viewModel::stopScan, Modifier.weight(1f), icon = LfaIcon.SEARCH)
            } else {
                DialButton("Scan", scan, Modifier.weight(1f), main = state.connectedName == null, icon = LfaIcon.SEARCH)
            }
            DialButton("Demo adapter", viewModel::connectMock, Modifier.weight(1f))
        }
        state.devices.forEach { DeviceRow(it, viewModel, onConnectedHint) }
        if (state.devices.isEmpty()) Hint("No adapters yet. Demo adapter works without hardware.")
        if (state.devices.any { it.kind == TransportKind.CLASSIC_SPP && !it.bonded }) {
            Hint("Pair Classic adapters in Android Bluetooth settings before connecting.")
        }
        Hint("Android 12+: grant Scan, Connect, and Notifications. Classic Veepeak pairing PIN is usually 1234.")
        SectionTitle("Your car")
        Choices(VehicleProfiles.ALL.map { it.id to it.displayName }, state.profile.id) { viewModel.setProfile(VehicleProfiles.byId(it)) }
        AboutProfile(state.profile)
        SectionTitle("When the app starts")
        PanelCard {
            SwitchRow("Open on the dial", state.lfaCluster, viewModel::setLfaCluster)
            SwitchRow("Auto-start trip log", state.autoStart, {
                viewModel.setAutoStart(it)
                if (it) onConnectedHint()
            })
        }
    }
}

/** The adapter in use. Letting it go is rare, for example to use it with another app, so the button lives only here. */
@Composable
private fun CurrentLink(state: ObdUiState, onDisconnect: () -> Unit) {
    val waiting = state.connecting || (state.linkLost && (state.autoStart || state.checks.carTest.running))
    if (state.connectedName == null && !waiting) return
    PanelCard {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LfaGlyph(LfaIcon.LINK, if (waiting) Amber else EvGreen, size = 24.dp)
            Column(Modifier.weight(1f)) {
                Text(state.connectedName ?: "Connecting…", color = Silver, fontSize = 16.sp)
                Text(state.status, color = Muted, fontSize = 13.sp)
            }
            DialButton(if (waiting) "Cancel" else "Disconnect", onDisconnect)
        }
    }
}

@Composable
private fun AboutProfile(profile: VehicleProfile) = Explained(
    startOpen = false,
    headline = {
        Text("About this profile", color = Silver, fontSize = 15.sp)
        Text(profile.summary, color = Muted, fontSize = 13.sp)
    },
) {
    if (profile.hasCentralGateway) {
        Text("This profile expects a possible Central Gateway on the OBD port. Missing PIDs show as no response.", color = Amber, fontSize = 14.sp)
    }
    profile.notes.forEach { Hint(it) }
}

@Composable
private fun DeviceRow(device: DiscoveredDevice, viewModel: ObdViewModel, onConnectedHint: () -> Unit) = PanelCard {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        LfaGlyph(LfaIcon.LINK, if (device.likelyObd) Ice else Muted, size = 24.dp)
        Column(Modifier.weight(1f)) {
            Text(device.name, color = Silver, fontSize = 16.sp)
            Text("${device.kind} ${device.address ?: ""} ${if (device.likelyObd) "· likely OBD" else ""}", color = Muted, fontSize = 13.sp)
        }
        DialButton("Connect", {
            viewModel.connectDevice(device)
            onConnectedHint()
        }, main = device.likelyObd)
    }
}
