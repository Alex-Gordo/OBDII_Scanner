package dev.is300h.obd.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import dev.is300h.obd.pid.PowerFlowState

@Composable
internal fun PowerFlowCanvas(flow: PowerFlowState) {
    val active = MaterialTheme.colorScheme.primary
    val idle = MaterialTheme.colorScheme.outline
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp)) {
            Text("Power flow · ${flow.mode.name.lowercase()}", style = MaterialTheme.typography.titleSmall)
            Canvas(Modifier.fillMaxWidth().height(180.dp)) {
                val w = size.width
                val h = size.height
                val engine = Offset(w * 0.18f, h * 0.28f)
                val mg1 = Offset(w * 0.50f, h * 0.28f)
                val battery = Offset(w * 0.82f, h * 0.28f)
                val mg2 = Offset(w * 0.50f, h * 0.72f)
                val wheels = Offset(w * 0.18f, h * 0.72f)
                fun node(center: Offset, title: String) {
                    drawCircle(color = idle, radius = 28f, center = center, style = Stroke(width = 3f))
                }
                fun arrow(from: Offset, to: Offset, on: Boolean) {
                    drawLine(if (on) active else idle, from, to, strokeWidth = if (on) 6f else 2f)
                }
                arrow(engine, mg1, flow.engineToMg1)
                arrow(mg1, battery, flow.mg1ToBattery)
                arrow(battery, mg2, flow.batteryToMg2)
                arrow(mg2, battery, flow.mg2ToBattery)
                arrow(mg2, wheels, flow.mg2ToWheels)
                arrow(wheels, mg2, flow.wheelsToMg2)
                arrow(engine, wheels, flow.engineToWheels)
                node(engine, "ICE")
                node(mg1, "MG1")
                node(battery, "HV")
                node(mg2, "MG2")
                node(wheels, "Wheels")
            }
            Text("ICE · MG1 · HV battery · MG2 · wheels. Arrows light when that path is active.", style = MaterialTheme.typography.bodySmall)
            Text(
                "Battery ${flow.batteryKw?.let { "%.2f kW".format(it) } ?: "—"} · MG2 ${flow.mg2Kw?.let { "%.2f kW".format(it) } ?: "—"}",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
