package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
internal fun Dashboard(look: DesignLook) {
    val big = look.direction == DesignDirection.RACING_TELEMETRY
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Hero(look, "RPM", DemoData.rpm.toString(), Modifier.weight(1f), big)
        Hero(look, "km/h", DemoData.speed.toString(), Modifier.weight(1f), big)
    }
    Spacer(Modifier.height(10.dp))
    Metric(look, "Coolant", "${DemoData.coolant} °C")
    Metric(look, "12 V system", "${DemoData.voltage} V")
    Metric(look, "Throttle", "18 %")
    Metric(look, "Load", "34 %")
    if (look.direction == DesignDirection.HYBRID_ECO) {
        Spacer(Modifier.height(8.dp))
        Text("EV share this trip  41%", color = look.accent, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
internal fun Overview(look: DesignLook) {
    Metric(look, "SOC", "${DemoData.soc} %")
    Metric(look, "Pack power", "${DemoData.packKw} kW assist")
    Spacer(Modifier.height(8.dp))
    Text("Power flow", style = MaterialTheme.typography.titleMedium)
    Canvas(Modifier.fillMaxWidth().height(if (look.direction == DesignDirection.HYBRID_ECO) 220.dp else 170.dp)) {
        val ice = Offset(size.width * 0.18f, size.height * 0.28f)
        val mg1 = Offset(size.width * 0.50f, size.height * 0.28f)
        val hv = Offset(size.width * 0.82f, size.height * 0.28f)
        val mg2 = Offset(size.width * 0.50f, size.height * 0.74f)
        val wheels = Offset(size.width * 0.18f, size.height * 0.74f)
        fun link(a: Offset, b: Offset, on: Boolean) {
            drawLine(if (on) look.accent else look.colors.outline, a, b, strokeWidth = if (on) 8f else 3f, cap = StrokeCap.Round)
        }
        link(ice, mg1, true)
        link(mg1, hv, false)
        link(hv, mg2, true)
        link(mg2, wheels, true)
        listOf(ice, mg1, hv, mg2, wheels).forEach {
            drawCircle(look.gauge, radius = 26f, center = it, style = Stroke(width = 4f))
        }
    }
    Metric(look, "MG2", "1420 rpm · 86 Nm")
    Metric(look, "Inverter", "48 °C")
}
