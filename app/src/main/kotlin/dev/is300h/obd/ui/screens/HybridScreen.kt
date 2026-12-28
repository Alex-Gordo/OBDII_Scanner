package dev.is300h.obd.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.sp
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
import kotlin.math.abs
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
    Caveat()
    HeroRow(
        HeroValue(num(hybrid.socPercent, 0), "%", "Charge"),
        HeroValue(num(hybrid.packPowerKw?.let(::abs), 1), "kW", hybrid.packPowerKw.let { if (it == null || abs(it) < 0.05) "Power" else if (it < 0) "Going in" else "Coming out" }),
        HeroValue(num(hybrid.packVoltageV, 0), "V", "Pack"),
    )
    StatGrid(
        Stat("CURRENT", num(hybrid.packCurrentA, 1), "A"),
        Stat("LOWEST", num(hybrid.minBlockV, 2), "V"),
        Stat("HIGHEST", num(hybrid.maxBlockV, 2), "V"),
        Stat("MAX CHARGE", num(hybrid.chargeLimitKw?.let(::abs), 0), "kW"),
        Stat("MAX OUTPUT", num(hybrid.dischargeLimitKw, 0), "kW"),
        Stat("FAN", hybrid.coolingFanMode?.toString() ?: "—", ""),
    )
    VoltageDiffLamp(hybrid.deltaBlockV ?: diff.pairDeltaV, diff)
    if (hybrid.mixedBlockWidths) Hint("Raw max−min ${fmt(hybrid.rawDeltaBlockV)} (mixed 16/32 V sense blocks).")
    if (hybrid.temperaturesC.isNotEmpty()) {
        StatGrid(*hybrid.temperaturesC.map { Stat(it.name.replace("TB", "Battery ").uppercase(), num(it.celsius, 1), "°C") }.toTypedArray())
    }
    Blocks(hybrid)
    Sources(state)
}

/** Every block as a bar and as a number. */
@Composable
private fun Blocks(hybrid: HybridSnapshot) {
    val volts = hybrid.blockVolts
    if (volts.isEmpty()) {
        Text("No block voltages yet.")
        return
    }
    BlockBars(volts.map { it.toFloat() })
    Hint("One column per block. Amber only marks the highest and the lowest, on a stretched scale.")
    Explained(startOpen = false, headline = { Text("Every block in numbers", color = Silver, fontSize = 15.sp) }) {
        val ohms = hybrid.blockResistancesOhm
        ValueRows(volts.mapIndexed { i, v -> "${hybrid.blockLabel} ${i + 1}" to listOfNotNull(fmt(v), ohms.getOrNull(i)?.let { "%.3f Ω".format(it) }).joinToString(" · ") })
    }
}

@Composable
internal fun Caveat() = Hint("Community-sourced, verify on the car. A dash means no response.")

@Composable
private fun Sources(state: ObdUiState) = Explained(
    startOpen = false,
    headline = {
        Text("Where these numbers come from", color = Silver, fontSize = 15.sp)
        Hint("Requests and which of them the car answered")
    },
) {
    if (state.profile.hasCentralGateway) Hint("CGW note: some TNGA addresses differ. Use Terminal or Explorer if a PID stays silent.")
    Hint("Profile: ${state.profile.displayName}. Charge read with ${state.hybrid.socSource ?: "no response"}. Resistance: community 2195.")
    ValueRows(state.hybrid.pidStatus.toList())
}
