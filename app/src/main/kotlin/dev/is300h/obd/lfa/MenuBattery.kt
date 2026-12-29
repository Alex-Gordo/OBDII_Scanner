package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import dev.is300h.obd.health.HealthBand
import kotlin.math.roundToInt

@Composable
internal fun BatteryDetails(reading: ClusterReading, actions: ClusterActions) {
    ScoreCard(reading, actions)
    StatGrid(
        Stat("MIN / MAX", "${dec(reading.blockMin, 2)} / ${dec(reading.blockMax, 2)}", "V", wide = true),
        Stat("GAP", dec(reading.blockDelta, 2), "V", Ice),
        Stat("TEMP", reading.hvTempC?.roundToInt().orDash(), "°C"),
    )
    // One lost answer empties the list. The bars then go dark and keep their place.
    val columns = rememberLast(reading.connected to reading.demo, reading.blocks.size.takeIf { it > 0 })
    if (columns == null) {
        Text("Waiting for HV block data", color = Muted, fontSize = 14.sp)
        return
    }
    BlockBars(reading.blocks, columns)
    Hint(
        "One column per battery block. Amber marks the highest and the lowest, and the gap is the difference between them. " +
            "About 0.1 to 0.2 V is typical. From 0.3 V, keep an eye on it.",
    )
}

@Composable
private fun ScoreCard(reading: ClusterReading, actions: ClusterActions) {
    val health = reading.health
    Explained(
        startOpen = false,
        headline = {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontSize = 24.sp, fontWeight = FontWeight.SemiBold)) { append(health?.score.orDash()) }
                    withStyle(SpanStyle(Muted, 12.sp)) { append(" / 100   ") }
                    withStyle(SpanStyle(bandTint(health?.band), 15.sp)) { append(health?.band?.title ?: "No score yet") }
                },
                color = Silver,
            )
            Text(if (health == null) "Tap for how to get one" else "Battery score · ${health.tested}", color = Muted, fontSize = 13.sp)
        },
    ) {
        if (health == null) {
            Explanation("How to get one", "Run the guided test: stand still, accelerate hard when it is safe, then stand still again.")
        } else {
            Explanation("What it means", health.band.meaning)
            Text("Why ${health.score}", color = Muted, fontSize = 12.sp)
            health.losses.forEach { ScoreLine(it.reason, if (it.points == 0) "0" else "−${it.points}") }
        }
        Hint(
            "The score starts at 100 and loses points for uneven blocks and heat. It is this app's estimate, not a Lexus diagnosis.",
        )
        if (reading.connected && !reading.demo) {
            MenuLink(if (health == null) "Open the battery test" else "Test again", actions.onBatteryTest)
        }
    }
}

@Composable
private fun ScoreLine(reason: String, points: String) = Row(Modifier.fillMaxWidth()) {
    Text(reason, color = Silver, fontSize = 14.sp, modifier = Modifier.weight(1f))
    Text(points, color = Silver, fontSize = 14.sp)
}

private fun bandTint(band: HealthBand?) = when (band) {
    HealthBand.GOOD -> EvGreen
    HealthBand.WATCH -> Amber
    HealthBand.CHECK -> Hot
    null -> Muted
}
