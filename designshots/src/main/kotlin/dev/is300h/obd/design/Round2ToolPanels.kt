package dev.is300h.obd.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Battery(look: Round2Look) {
    val min = Round2Data.blocks.min()
    val max = Round2Data.blocks.max()
    Metric(look, "Health score", "86 / 100")
    Metric(look, "Blocks", "16 · NiMH sense blocks")
    Metric(look, "Min / max", "${"%.2f".format(min)} / ${"%.2f".format(max)} V")
    Metric(look, "Delta", "${"%.2f".format(max - min)} V · healthy band 0.10–0.30 V")
    Spacer(Modifier.height(6.dp))
    BlockBars(look)
    Text("Block 1–16 · highlighted min/max", color = look.muted, fontSize = 12.sp, fontFamily = look.font)
    Spacer(Modifier.height(6.dp))
    Text("Score history", color = look.text, fontFamily = look.font)
    Sparkline(Round2Data.healthHistory.map { it.toFloat() }, look.accent)
    Metric(look, "Last tests", Round2Data.healthHistory.joinToString(" → "))
    Metric(look, "Load delta", "0.22 V under load · rest 0.12 V")
}

@Composable
internal fun Audio(look: Round2Look) {
    Metric(look, "Stage", "Stage 1 · head-unit only")
    Metric(look, "Target", "Rock/metal · 60–100 Hz punch")
    Spacer(Modifier.height(6.dp))
    RtaChart(look)
    Text("Accent = measured · secondary = target", color = look.muted, fontSize = 12.sp, fontFamily = look.font)
    Metric(look, "63–125 Hz", "+2.6 dB vs target · Bass -1")
    Metric(look, "1 kHz", "-0.3 dB · Mid 0")
    Metric(look, "4–8 kHz", "-1.6 dB · Treble +1")
    Metric(look, "Advice", "Bass -1, Mid 0, Treble +1")
    Metric(look, "Balance", "centered · recheck after polarity")
    Text("Phone mic uncalibrated. Recommendations stay on Bass/Mid/Treble.", color = look.muted, fontSize = 12.sp, fontFamily = look.font)
}

@Composable
internal fun Alerts(look: Round2Look) {
    Round2Data.alerts.forEach { (severity, title, detail) ->
        val color = when (severity) {
            "HIGH" -> look.danger
            "WATCH" -> look.warning
            else -> look.ok
        }
        Column(
            Modifier.fillMaxWidth().padding(vertical = 4.dp).background(look.surface, RoundedCornerShape(look.radius)).padding(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(severity, color = color, fontFamily = look.font, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Spacer(Modifier.width(8.dp))
                Text(title, color = look.text, fontFamily = look.font, fontWeight = FontWeight.SemiBold)
            }
            Text(detail, color = look.muted, fontFamily = look.font, fontSize = 12.sp)
        }
    }
}
