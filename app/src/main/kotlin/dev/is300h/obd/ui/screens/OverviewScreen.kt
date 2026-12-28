package dev.is300h.obd.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import dev.is300h.obd.lfa.BlockBars
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Stat
import dev.is300h.obd.lfa.StatGrid
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.PowerFlow
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.SectionTitle

private const val GENERIC = "Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h."

@Composable
internal fun OverviewScreen(state: ObdUiState) = Page {
    if (!state.profile.hybridSupported) {
        Text(GENERIC)
        return@Page
    }
    val live = state.live
    val hybrid = state.hybrid
    val flow = PowerFlow.compute(live, hybrid)
    Caveat()
    HeroRow(
        HeroValue(live.speedKmh?.toString() ?: "—", "km/h", "Speed"),
        HeroValue(num(live.rpm, 0), "r/min", "Engine"),
        HeroValue(num(hybrid.socPercent, 0), "%", "Battery"),
    )
    PowerFlowCard(flow)
    MotorTiles(hybrid)
    SectionTitle("Hybrid battery")
    StatGrid(
        Stat("VOLTAGE", num(hybrid.packVoltageV, 1), "V"),
        Stat("CURRENT", num(hybrid.packCurrentA, 1), "A"),
        Stat("POWER", num(hybrid.packPowerKw ?: flow.batteryKw, 1), "kW"),
        Stat("MAX CHARGE", num(hybrid.chargeLimitKw, 0), "kW"),
        Stat("MAX OUTPUT", num(hybrid.dischargeLimitKw, 0), "kW"),
        Stat("FAN", hybrid.coolingFanMode?.toString() ?: "—", ""),
    )
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
    if (hybrid.blockVolts.isNotEmpty()) {
        BlockBars(hybrid.blockVolts.map { it.toFloat() })
        Hint("One column per block. Amber only marks the highest and the lowest.")
    }
    Hint(
        "Battery power is plus while it helps and minus while it charges. The charge limit is negative for the same reason. See PIDS.md.",
    )
}

@Composable
private fun MotorTiles(hybrid: HybridSnapshot) {
    SectionTitle("Motors")
    StatGrid(
        Stat("MG1 SPEED", num(hybrid.mg1Rpm, 0), "r/min"),
        Stat("MG1 TORQUE", num(hybrid.mg1TorqueNm, 1), "Nm"),
        Stat("MG1 TEMP", num(hybrid.mg1TempC, 0), "°C"),
        Stat("MG2 SPEED", num(hybrid.mg2Rpm, 0), "r/min"),
        Stat("MG2 TORQUE", num(hybrid.mg2TorqueNm, 1), "Nm"),
        Stat("MG2 TEMP", num(hybrid.mg2TempC, 0), "°C"),
        Stat("INVERTER 1", num(hybrid.inverterMg1TempC, 0), "°C"),
        Stat("INVERTER 2", num(hybrid.inverterMg2TempC, 0), "°C"),
        Stat("INV. COOLANT", num(hybrid.inverterCoolantC, 0), "°C"),
    )
}
