package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.Stat
import dev.is300h.obd.lfa.StatGrid
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.PowerFlowState
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.energy.EnergyScene
import dev.is300h.obd.ui.energy.EnergySentences
import dev.is300h.obd.ui.energy.energyWords
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.SteadyText
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.math.abs

@Composable
internal fun Headline(state: ObdUiState, flow: PowerFlowState) {
    val words = energyWords(flow, state.live, state.hybrid)
    Column(Modifier.semantics(mergeDescendants = true) {}) {
        Text(words.title, color = words.tint, fontSize = 24.sp, lineHeight = 28.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold)
        SteadyText(words.text, EnergySentences, TextStyle(color = Silver, fontSize = 14.sp, lineHeight = 18.sp))
    }
}

@Composable
internal fun Numbers(state: ObdUiState, flow: PowerFlowState) {
    val hybrid = state.hybrid
    val rpm = state.live.rpm
    val kw = hybrid.packPowerKw ?: flow.batteryKw
    HeroRow(
        HeroValue(num(hybrid.socPercent, 0), "%", "Battery"),
        HeroValue(state.live.speedKmh?.toString() ?: "—", "km/h", "Speed"),
        if (rpm != null && rpm < 400) HeroValue("OFF", " ", "Engine", Muted) else HeroValue(num(rpm, 0), "r/min", "Engine"),
    )
    PowerRow("Hybrid battery", kw, "charging", "giving")
    PowerRow("Motor MG2", flow.mg2Kw, "braking", "driving")
}

/** The name and the number stay where they are. Only the word between them changes. */
@Composable
private fun PowerRow(name: String, kw: Double?, below: String, above: String) = Row(Modifier.fillMaxWidth()) {
    val word = if (kw == null || abs(kw) < 0.3) "" else if (kw < 0) "$below  " else "$above  "
    Text(name, Modifier.weight(1f), color = Muted, maxLines = 1)
    Text("$word${num(kw?.let(::abs), 1)} kW", color = Silver, fontWeight = FontWeight.Medium, maxLines = 1)
}

@Composable
internal fun Scene(state: ObdUiState, flow: PowerFlowState) = EnergyScene(
    flow, state.live.speedKmh ?: 0, state.hybrid.socPercent,
    // The IS drives its rear wheels, the ES its front wheels.
    rearDrive = state.profile.id == VehicleProfiles.IS_300H_2019.id,
    modifier = Modifier.fillMaxWidth(),
)

@Composable
internal fun MotorTiles(hybrid: HybridSnapshot) = StatGrid(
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
