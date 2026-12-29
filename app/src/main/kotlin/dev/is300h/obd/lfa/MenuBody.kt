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
internal fun MenuBody(reading: ClusterReading, menu: ClusterMenu, sport: Boolean, actions: ClusterActions, portrait: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        when (menu) {
            ClusterMenu.DASHBOARD -> Unit
            ClusterMenu.HYBRID -> HybridDetails(reading, actions)
            ClusterMenu.BATTERY -> BatteryDetails(reading, actions)
            ClusterMenu.AUDIO -> AudioDetails(reading.audio, actions)
            ClusterMenu.ALERTS -> {
                AlertList(reading.activeAlerts)
                if (reading.connected && !reading.demo) MenuLink("Why is the light on?", actions.onFaultCheck)
                // Under the button, and with its lines kept, so a lost answer does not move what can be tapped.
                val silent = reading.blindSpots.takeIf { it.isNotEmpty() }?.joinToString()
                KeptLines(
                    "blind spots", silent?.let { "The car does not answer: $it. The app cannot warn you about these." },
                    color = Muted, fontSize = 13.sp, lineHeight = 18.sp,
                )
            }
            ClusterMenu.TRIP -> TripDetails(reading, actions)
            ClusterMenu.SETTINGS -> SettingsControls(reading, sport, portrait, actions)
        }
    }
}

@Composable
private fun HybridDetails(reading: ClusterReading, actions: ClusterActions) {
    StatGrid(
        Stat("ENGINE", if (reading.ev) "Off" else reading.rpmText, if (reading.ev) "" else "r/min"),
        Stat("MG1", reading.mg1Rpm?.roundToInt().orDash(), "r/min"),
        Stat("MG2", reading.mg2Rpm?.roundToInt().orDash(), "r/min"),
        Stat("SOC", dec(reading.soc, 1), "%"),
        Stat("PACK", dec(reading.packKw, 1), "kW"),
        Stat("INVERTER", reading.inverterC?.roundToInt().orDash(), "°C"),
    )
    // Above the explanation, so a phone on its side shows it without scrolling.
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        MenuLink("All sensors", actions.onSensors, Modifier.weight(1f))
        MenuLink("Test my car", actions.onCarTest, Modifier.weight(1f))
    }
    Hint(
        "MG1 starts the engine and makes electricity. MG2 drives the wheels and recovers energy when braking. " +
            "PACK is the battery's power: plus while it helps, minus while it charges.",
    )
}

@Composable
private fun TripDetails(reading: ClusterReading, actions: ClusterActions) {
    StatGrid(
        Stat("DISTANCE", dec(reading.tripKm, 1), "km"),
        Stat("TIME", reading.tripMin.orDash(), "min"),
        Stat("EV SHARE", reading.evShare?.roundToInt().orDash(), "%"),
        Stat("FUEL RATE", dec(reading.fuelRate, 1), "L/h"),
        Stat("AVERAGE", dec(reading.consumption, 1), "L/100"),
        Stat("12 V", dec(reading.volts, 2), "V"),
    )
    Hint("EV share is the part of the distance driven with the engine off.")
    MenuLink("Statistics", actions.onStats)
}

/** A quiet sentence that explains the numbers above it. */
@Composable
internal fun Hint(text: String) = Text(text, color = Muted, fontSize = 13.sp, lineHeight = 18.sp)

@Composable
internal fun Pair(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Muted, fontSize = 11.sp, modifier = Modifier.width(64.dp))
        Text(value, color = Silver, fontSize = 14.sp)
    }
}
