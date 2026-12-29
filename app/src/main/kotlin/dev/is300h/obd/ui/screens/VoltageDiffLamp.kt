package dev.is300h.obd.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Explained
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.SteadyNumber
import dev.is300h.obd.lfa.band
import dev.is300h.obd.pid.VoltageDiff
import dev.is300h.obd.ui.kit.StatusTag

/** How even the battery blocks are, with the guidance behind a tap. */
@Composable
internal fun VoltageDiffLamp(delta: Double?, diff: VoltageDiff.Result) {
    val band = VoltageDiff.bandFor(delta)
    val tint = when (band) {
        VoltageDiff.Band.HEALTHY -> EvGreen
        VoltageDiff.Band.WATCH -> Amber
        VoltageDiff.Band.HIGH -> Hot
        VoltageDiff.Band.UNKNOWN -> Muted
    }
    Explained(startOpen = band == VoltageDiff.Band.HIGH, headline = {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Voltage diff", Modifier.weight(1f), color = Silver, fontSize = 15.sp)
            StatusTag(VoltageDiff.label(band), tint)
            SteadyNumber("8.888 V") { widest ->
                Text(widest ?: fmt(delta), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }) {
        if (diff.mixedWidths) Hint("Mixed sense-block widths: pair Δ ${fmt(diff.pairDeltaV)}, raw Δ ${fmt(diff.rawDeltaV)}.")
        Hint(VoltageDiff.GUIDANCE)
    }
}
