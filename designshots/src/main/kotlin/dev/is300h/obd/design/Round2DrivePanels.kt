package dev.is300h.obd.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun Dashboard(look: Round2Look) {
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
internal fun LandscapeDash(look: Round2Look) {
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
internal fun Overview(look: Round2Look) {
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
