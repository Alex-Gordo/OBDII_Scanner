package dev.is300h.obd.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.BlockBars
import dev.is300h.obd.lfa.Explained
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.Stat
import dev.is300h.obd.lfa.StatGrid
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.kit.HeroRow
import dev.is300h.obd.ui.kit.HeroValue
import dev.is300h.obd.ui.kit.Page
import dev.is300h.obd.ui.kit.SectionTitle
import kotlin.math.max
import kotlin.math.min

@Composable
internal fun HybridScreen(state: ObdUiState) = Page {
    if (!state.profile.hybridSupported) {
        Text("Generic OBD-II has no hybrid PIDs. Pick IS 300h or ES 300h.")
        return@Page
    }
    val hybrid = state.hybrid
    val diff = VoltageDiff.evaluate(hybrid.blockVolts)
    HeroRow(
        HeroValue(num(hybrid.socPercent, 0), "%", "Charge"),
        HeroValue(num(hybrid.packPowerKw, 1), "kW", "Power"),
        HeroValue(num(hybrid.packVoltageV, 0), "V", "Pack"),
    )
    StatGrid(
        Stat("CURRENT", num(hybrid.packCurrentA, 1), "A"),
        Stat("LOWEST", num(hybrid.minBlockV, 2), "V"),
        Stat("HIGHEST", num(hybrid.maxBlockV, 2), "V"),
    )
    VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
    if (hybrid.mixedBlockWidths) Hint("Raw max−min ${fmt(hybrid.rawDeltaBlockV)} (mixed 16/32 V sense blocks).")
    Blocks(hybrid)
    if (hybrid.temperaturesC.isNotEmpty()) {
        SectionTitle("Temperatures")
        StatGrid(*hybrid.temperaturesC.map { Stat(it.name.uppercase(), num(it.celsius, 1), "°C") }.toTypedArray())
    }
    Sources(state)
}

/** Every block as a bar and as a number, with the lowest and highest in amber. */
@Composable
private fun Blocks(hybrid: HybridSnapshot) {
    val volts = hybrid.blockVolts
    SectionTitle("Blocks")
    if (volts.isEmpty()) {
        Text("No block voltages yet.")
        return
    }
    BlockBars(volts.map { it.toFloat() })
    val edge = if (volts.max() > volts.min()) setOf(volts.min(), volts.max()) else emptySet()
    val ohms = hybrid.blockResistancesOhm
    StatGrid(
        *volts.mapIndexed { i, v ->
            Stat("${hybrid.blockLabel.uppercase()} ${i + 1}", "%.3f".format(v), "V", if (v in edge) Amber else Color.White)
        }.toTypedArray(),
    )
    if (ohms.isNotEmpty()) {
        SectionTitle("Internal resistance")
        StatGrid(*ohms.mapIndexed { i, ohm -> Stat("${hybrid.blockLabel.uppercase()} ${i + 1}", "%.3f".format(ohm), "Ω") }.toTypedArray())
    }
}

@Composable
private fun Sources(state: ObdUiState) = Explained(
    startOpen = false,
    headline = {
        Text("Where these numbers come from", color = Silver, fontSize = 15.sp)
        Text("Community-sourced, verify on the car", color = Amber, fontSize = 13.sp)
    },
) {
    if (state.profile.hasCentralGateway) Hint("CGW note: some TNGA addresses differ. Use Terminal or Explorer if a PID stays silent.")
    Hint("Profile: ${state.profile.displayName}. Charge read with ${state.hybrid.socSource ?: "no response"}. Resistance: community 2195.")
    ValueRows(state.hybrid.pidStatus.toList())
}
