package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun MenuBody(reading: ClusterReading, menu: ClusterMenu, sport: Boolean, actions: ClusterActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        when (menu) {
            ClusterMenu.DASHBOARD -> Unit
            ClusterMenu.HYBRID -> StatGrid(
                Stat("ENGINE", if (reading.ev) "Off" else reading.rpmText, if (reading.ev) "" else "r/min"),
                Stat("MG1", reading.mg1Rpm?.roundToInt().orDash(), "r/min"),
                Stat("MG2", reading.mg2Rpm?.roundToInt().orDash(), "r/min"),
                Stat("SOC", dec(reading.soc, 1), "%"),
                Stat("PACK", dec(reading.packKw, 1), "kW"),
                Stat("INVERTER", reading.inverterC?.roundToInt().orDash(), "°C"),
            )
            ClusterMenu.BATTERY -> {
                StatGrid(
                    Stat("SCORE", reading.healthScore.orDash(), "/ 100"),
                    Stat("MIN / MAX", "${dec(reading.blockMin, 2)} / ${dec(reading.blockMax, 2)}", "V"),
                    Stat("DELTA", dec(reading.blockDelta, 2), "V", Ice),
                )
                if (reading.blocks.isEmpty()) {
                    Text("Waiting for HV block data", color = Muted, fontSize = 14.sp)
                } else {
                    BlockBars(reading.blocks)
                }
                Text("Pack temperature ${reading.hvTempC?.roundToInt().orDash()} °C", color = Muted, fontSize = 13.sp)
            }
            ClusterMenu.AUDIO -> {
                Pair("STAGE", "Stage 1 · head unit")
                Pair("TARGET", "Rock / metal")
                if (reading.rtaDb.isEmpty()) {
                    Text("No sound measurement yet", color = Muted, fontSize = 14.sp)
                } else {
                    RtaCurve(reading)
                    Pair("ADVICE", reading.audioAdvice)
                }
            }
            ClusterMenu.ALERTS -> AlertList(reading.activeAlerts)
            ClusterMenu.TRIP -> StatGrid(
                Stat("DISTANCE", dec(reading.tripKm, 1), "km"),
                Stat("TIME", reading.tripMin.orDash(), "min"),
                Stat("EV SHARE", reading.evShare?.roundToInt().orDash(), "%"),
                Stat("FUEL RATE", dec(reading.fuelRate, 1), "L/h"),
                Stat("AVERAGE", dec(reading.consumption, 1), "L/100"),
                Stat("12 V", dec(reading.volts, 2), "V"),
            )
            ClusterMenu.SETTINGS -> SettingsControls(sport, actions)
        }
    }
}

@Composable
internal fun Pair(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.width(64.dp))
        Text(value, color = Silver, fontSize = 14.sp)
    }
}
