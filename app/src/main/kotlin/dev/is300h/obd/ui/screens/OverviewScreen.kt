package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.pid.PowerFlow
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.energy.withPullingAway
import dev.is300h.obd.ui.kit.DialButton
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.Verdict

private const val GENERIC = "Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h."

/** Where the power goes, as a moving picture, with the numbers around it. */
@Composable
internal fun OverviewScreen(state: ObdUiState, onSensors: () -> Unit) = Page {
    if (!state.profile.hybridSupported) {
        Verdict(LfaIcon.HYBRID, Muted, "No hybrid readings", GENERIC)
        DialButton("All sensors", onSensors, Modifier.fillMaxWidth(), main = true)
        return@Page
    }
    val flow = PowerFlow.compute(state.live, state.hybrid).withPullingAway(state.live, state.hybrid)
    if (LocalConfiguration.current.screenWidthDp >= 720) {
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column(Modifier.weight(1.1f)) { Scene(state, flow) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Headline(state, flow)
                Numbers(state, flow)
                MotorTiles(state.hybrid)
            }
        }
    } else {
        Headline(state, flow)
        Numbers(state, flow)
        Scene(state, flow)
        MotorTiles(state.hybrid)
    }
    Hint("Orange is engine power, blue is electric drive, green charges the battery. MG1 and MG2 are the two electric motors. A dash means no response. Community-sourced, verify on the car.")
}
