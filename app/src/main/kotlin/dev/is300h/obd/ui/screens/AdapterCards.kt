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
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.waitingForCar
import dev.is300h.obd.ui.ObdViewModel
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.PanelCard

/** The adapter in use. Letting it go is rare, for example to use it with another app, so the button lives only here. */
@Composable
internal fun CurrentLink(state: ObdUiState, onDisconnect: () -> Unit) {
    val waiting = state.waitingForCar
    if (state.connectedName == null && !waiting) {
        // Why a scan or a connection failed, and what to do about it.
        if (state.status.isNotBlank()) Text(state.status, color = Silver)
        return
    }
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
internal fun DeviceRow(device: DiscoveredDevice, viewModel: ObdViewModel, onConnectedHint: () -> Unit) = PanelCard {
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
