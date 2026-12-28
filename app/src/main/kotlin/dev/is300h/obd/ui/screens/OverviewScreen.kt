package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.Stat
import dev.is300h.obd.lfa.StatGrid
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.PowerFlow
import dev.is300h.obd.pid.PowerFlowState
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.energy.EnergyScene
import dev.is300h.obd.ui.energy.energyWords
import dev.is300h.obd.ui.energy.withPullingAway
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.math.abs

private const val GENERIC = "Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h."

/** Where the power goes, as a moving picture, with the numbers around it. */
@Composable
internal fun OverviewScreen(state: ObdUiState) = Page {
    if (!state.profile.hybridSupported) {
        Text(GENERIC)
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

@Composable
private fun Headline(state: ObdUiState, flow: PowerFlowState) {
    val words = energyWords(flow, (state.live.speedKmh ?: 0) >= 3)
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(words.title, color = words.tint, fontSize = 24.sp, lineHeight = 28.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold)
        Text(words.text, color = Silver, fontSize = 14.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun Numbers(state: ObdUiState, flow: PowerFlowState) {
    val hybrid = state.hybrid
    val rpm = state.live.rpm
    val kw = hybrid.packPowerKw ?: flow.batteryKw
    HeroRow(
        HeroValue(num(hybrid.socPercent, 0), "%", "Battery"),
        HeroValue(state.live.speedKmh?.toString() ?: "—", "km/h", "Speed"),
        if (rpm != null && rpm < 400) HeroValue("OFF", " ", "Engine", Muted) else HeroValue(num(rpm, 0), "r/min", "Engine"),
    )
    val direction = if (kw == null || abs(kw) < 0.3) "Battery power" else if (kw < 0) "Going into the battery" else "Coming from the battery"
    ValueRows(listOf(direction to "${num(kw?.let(::abs), 1)} kW"))
}

@Composable
private fun Scene(state: ObdUiState, flow: PowerFlowState) = EnergyScene(
    flow, state.live.speedKmh ?: 0, state.hybrid.socPercent,
    // The IS drives its rear wheels, the ES its front wheels.
    rearDrive = state.profile.id == VehicleProfiles.IS_300H_2019.id,
    modifier = Modifier.fillMaxWidth(),
)

@Composable
private fun MotorTiles(hybrid: HybridSnapshot) = StatGrid(
    Stat("MG1 SPEED", num(hybrid.mg1Rpm, 0), "r/min"),
    Stat("MG1 TORQUE", num(hybrid.mg1TorqueNm, 0), "Nm"),
    Stat("MG1 TEMP", num(hybrid.mg1TempC, 0), "°C"),
    Stat("MG2 SPEED", num(hybrid.mg2Rpm, 0), "r/min"),
    Stat("MG2 TORQUE", num(hybrid.mg2TorqueNm, 0), "Nm"),
    Stat("MG2 TEMP", num(hybrid.mg2TempC, 0), "°C"),
    Stat("INVERTER 1", num(hybrid.inverterMg1TempC, 0), "°C"),
    Stat("INVERTER 2", num(hybrid.inverterMg2TempC, 0), "°C"),
    Stat("INV. COOLANT", num(hybrid.inverterCoolantC, 0), "°C"),
)
