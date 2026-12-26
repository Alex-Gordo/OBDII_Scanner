package dev.is300h.obd.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
fun Round2Host(look: Round2Look, screen: Round2Screen, landscape: Boolean = false) {
    Column(
        Modifier.fillMaxSize().background(look.background).padding(12.dp),
    ) {
        Text(look.direction.title.uppercase(), color = look.accent, fontFamily = look.font, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(if (landscape) "Dashboard · landscape" else screen.title, color = look.text, fontFamily = look.font, fontSize = 24.sp, fontWeight = FontWeight.SemiBold)
        Text("IS 300h · ${Round2Data.engineState} · demo", color = look.muted, fontFamily = look.font, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp))
        if (landscape || screen == Round2Screen.DASHBOARD) {
            if (landscape) LandscapeDash(look) else Dashboard(look)
        } else {
            when (screen) {
                Round2Screen.OVERVIEW -> Overview(look)
                Round2Screen.BATTERY -> Battery(look)
                Round2Screen.AUDIO -> Audio(look)
                Round2Screen.ALERTS -> Alerts(look)
                Round2Screen.DASHBOARD -> Dashboard(look)
            }
        }
    }
}

@Composable
private fun Dashboard(look: Round2Look) {
    Row(Modifier.fillMaxWidth().height(168.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GaugeFace(look, Round2Data.rpm, Round2Data.rpmMax, "RPM", "rpm", Round2Data.redline, ev = false, Modifier.weight(1f).fillMaxSize())
        GaugeFace(look, Round2Data.speed, Round2Data.speedMax, "SPEED", "km/h", modifier = Modifier.weight(1f).fillMaxSize())
    }
    Spacer(Modifier.height(8.dp))
    Metric(look, "Engine", "${Round2Data.engineState} · redline ${Round2Data.redline.toInt()} rpm")
    Metric(look, "Coolant", "${Round2Data.coolant} °C   min ${Round2Data.coolantMin}  max ${Round2Data.coolantMax}")
    Text("Coolant trend", color = look.muted, fontSize = 11.sp, fontFamily = look.font)
    Sparkline(Round2Data.coolantTrend, look.secondary)
    Metric(look, "12 V", "${Round2Data.volts} V   min ${Round2Data.voltsMin}  max ${Round2Data.voltsMax}")
    Text("12 V trend", color = look.muted, fontSize = 11.sp, fontFamily = look.font)
    Sparkline(Round2Data.voltTrend, look.accent)
    Metric(look, "SOC", "${Round2Data.soc} %")
    Metric(look, "EV share", "${Round2Data.evShare} % of trip")
    Metric(look, "Fuel rate", "${Round2Data.fuelRate} L/h")
    Metric(look, "Trip", "${Round2Data.tripKm} km · ${Round2Data.tripMin} min · ${Round2Data.consumption} L/100 km")
    Text("Speed trend", color = look.muted, fontSize = 11.sp, fontFamily = look.font)
    Sparkline(Round2Data.speedTrend, look.ok)
}

@Composable
private fun LandscapeDash(look: Round2Look) {
    Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(1.1f)) {
            Row(Modifier.fillMaxWidth().height(210.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GaugeFace(look, Round2Data.rpm, Round2Data.rpmMax, "RPM", "rpm", Round2Data.redline, modifier = Modifier.weight(1f).fillMaxSize())
                GaugeFace(look, Round2Data.speed, Round2Data.speedMax, "SPEED", "km/h", modifier = Modifier.weight(1f).fillMaxSize())
            }
            Spacer(Modifier.height(8.dp))
            Text("RPM trend", color = look.muted, fontSize = 12.sp, fontFamily = look.font)
            Sparkline(Round2Data.rpmTrend, look.accent)
            Text("Speed trend", color = look.muted, fontSize = 12.sp, fontFamily = look.font)
            Sparkline(Round2Data.speedTrend, look.secondary)
        }
        Column(Modifier.weight(1f)) {
            Metric(look, "State", Round2Data.engineState)
            Metric(look, "Coolant", "${Round2Data.coolant} °C  (${Round2Data.coolantMin}–${Round2Data.coolantMax})")
            Metric(look, "12 V", "${Round2Data.volts} V  min ${Round2Data.voltsMin}")
            Metric(look, "SOC", "${Round2Data.soc} %")
            Metric(look, "EV share", "${Round2Data.evShare} %")
            Metric(look, "Fuel rate", "${Round2Data.fuelRate} L/h")
            Metric(look, "Trip", "${Round2Data.tripKm} km · ${Round2Data.consumption} L/100 km")
            Metric(look, "Pack", "${Round2Data.packKw} kW")
        }
    }
}

@Composable
private fun Overview(look: Round2Look) {
    Row(Modifier.fillMaxWidth().height(120.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GaugeFace(look, Round2Data.rpm, Round2Data.rpmMax, "RPM", "rpm", Round2Data.redline, modifier = Modifier.weight(1f).fillMaxSize())
        GaugeFace(look, Round2Data.speed, Round2Data.speedMax, "SPEED", "km/h", modifier = Modifier.weight(1f).fillMaxSize())
    }
    Spacer(Modifier.height(8.dp))
    Text("Power flow · ASSIST", color = look.text, fontFamily = look.font, fontWeight = FontWeight.SemiBold)
    PowerFlowDiagram(look)
    Metric(look, "ENGINE", "${Round2Data.engineKw} kW · ${Round2Data.rpm.toInt()} rpm")
    Metric(look, "MG1", "generator · split path idle")
    Metric(look, "MG2", "${Round2Data.mg2Kw} kW · 1420 rpm · 86 Nm")
    Metric(look, "BATTERY", "SOC ${Round2Data.soc} % · ${Round2Data.packKw} kW discharge")
    Metric(look, "WHEELS", "${Round2Data.speed.toInt()} km/h")
    Metric(look, "Eco bar", "EV ${Round2Data.evShare} % · charge / eco / power")
}

@Composable
private fun Battery(look: Round2Look) {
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
private fun Audio(look: Round2Look) {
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
private fun Alerts(look: Round2Look) {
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

@Composable
private fun Metric(look: Round2Look, label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp).background(look.surface, RoundedCornerShape(look.radius)).padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, color = look.muted, fontFamily = look.font, fontSize = 13.sp)
        Text(value, color = look.text, fontFamily = look.font, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}
