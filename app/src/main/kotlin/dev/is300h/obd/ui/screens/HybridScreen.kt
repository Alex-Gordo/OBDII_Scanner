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
import dev.is300h.obd.lfa.rememberLast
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
    // One lost answer empties these lists. Their place stays, with dashes, until the car answers again.
    val seen = rememberLast(state.connectedName, hybrid.takeIf { it.blockVolts.isNotEmpty() })
    val temperatures = rememberLast(state.connectedName, hybrid.temperaturesC.ifEmpty { null })
    if (seen?.mixedBlockWidths == true) Hint("Raw max−min ${fmt(hybrid.rawDeltaBlockV)} (mixed 16/32 V sense blocks).")
    if (temperatures != null) StatGrid(*temperatures.map { known ->
        val now = hybrid.temperaturesC.firstOrNull { it.name == known.name }
        Stat(known.name.replace("TB", "Battery ").uppercase(), num(now?.celsius, 1), "°C")
    }.toTypedArray())
    Blocks(hybrid, seen)
    Sources(state)
}

/** Every block as a bar and as a number. */
@Composable
private fun Blocks(hybrid: HybridSnapshot, seen: HybridSnapshot?) {
    val volts = hybrid.blockVolts
    if (seen == null) {
        Text("No block voltages yet.")
        return
    }
    BlockBars(volts.map { it.toFloat() }, seen.blockVolts.size)
    Hint("One column per block. Amber only marks the highest and the lowest, on a stretched scale.")
    Explained(startOpen = false, headline = { Text("Every block in numbers", color = Silver, fontSize = 15.sp) }) {
        val ohms = hybrid.blockResistancesOhm
        ValueRows(seen.blockVolts.indices.map { i -> "${seen.blockLabel} ${i + 1}" to listOfNotNull(fmt(volts.getOrNull(i)), ohms.getOrNull(i)?.let { "%.3f Ω".format(it) }).joinToString(" · ") })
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
