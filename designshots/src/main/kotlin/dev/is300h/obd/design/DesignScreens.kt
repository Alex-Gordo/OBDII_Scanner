package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun DesignScreenHost(look: DesignLook, screen: DesignScreen) {
    MaterialTheme(colorScheme = look.colors, typography = look.typography, shapes = look.shapes) {
        Surface(Modifier.fillMaxSize(), color = look.colors.background) {
            Column(Modifier.fillMaxSize().padding(16.dp)) {
                Text(look.direction.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = look.accent)
                Text(screen.title, style = MaterialTheme.typography.headlineMedium)
                Text("IS 300h · demo data", style = MaterialTheme.typography.bodyMedium, color = look.colors.secondary)
                Spacer(Modifier.height(12.dp))
                when (screen) {
                    DesignScreen.DASHBOARD -> Dashboard(look)
                    DesignScreen.OVERVIEW -> Overview(look)
                    DesignScreen.BATTERY -> Battery(look)
                    DesignScreen.AUDIO -> Audio(look)
                    DesignScreen.ALERTS -> Alerts(look)
                }
                Spacer(Modifier.weight(1f))
                Nav(look, screen)
            }
        }
    }
}

@Composable
private fun Dashboard(look: DesignLook) {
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
private fun Overview(look: DesignLook) {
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

@Composable
private fun Battery(look: DesignLook) {
    val min = DemoData.blocks.min()
    val max = DemoData.blocks.max()
    Metric(look, "Health score", "86")
    Metric(look, "Block delta", "${"%.2f".format(max - min)} V")
    Spacer(Modifier.height(8.dp))
    Canvas(Modifier.fillMaxWidth().height(180.dp).background(look.colors.surfaceVariant)) {
        val barW = size.width / DemoData.blocks.size
        DemoData.blocks.forEachIndexed { index, volts ->
            val h = ((volts - 14.2) / 0.4 * size.height).toFloat().coerceIn(8f, size.height)
            drawRect(
                color = if (volts == min || volts == max) look.warning else look.accent,
                topLeft = Offset(index * barW + 4f, size.height - h),
                size = Size(barW - 8f, h),
            )
        }
    }
    Text("Min ${"%.2f".format(min)} V · max ${"%.2f".format(max)} V", style = MaterialTheme.typography.bodyMedium)
    Text("Guided rest / load test · demo", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Audio(look: DesignLook) {
    Metric(look, "Stage", "Stage 1 · HU only")
    Metric(look, "Target", "Rock/metal punchy")
    Spacer(Modifier.height(8.dp))
    Canvas(Modifier.fillMaxWidth().height(150.dp).background(look.colors.surface)) {
        val barW = size.width / DemoData.rta.size
        DemoData.rta.forEachIndexed { index, db ->
            val mid = size.height / 2f
            val h = (db / 6.0 * mid).toFloat()
            val top = if (h >= 0) mid - h else mid
            drawRect(look.accent, Offset(index * barW + 6f, top), Size(barW - 12f, kotlin.math.abs(h).coerceAtLeast(3f)))
        }
        drawLine(look.gauge, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), strokeWidth = 2f)
    }
    Metric(look, "Advice", "Bass -1, Mid 0, Treble +1")
    Text("Phone mic is uncalibrated. Stage 1 stays on head-unit controls.", style = MaterialTheme.typography.bodyMedium)
}

@Composable
private fun Alerts(look: DesignLook) {
    DemoData.alerts.forEachIndexed { index, line ->
        val color = if (index < 2) look.warning else look.accent
        Box(
            Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .background(look.colors.surface, MaterialTheme.shapes.medium)
                .padding(14.dp),
        ) {
            Text(line, color = color, style = MaterialTheme.typography.bodyMedium)
        }
    }
    Metric(look, "Used-car check", "MIL off · readiness complete")
    Metric(look, "Distance since clear", "1840 km")
}

@Composable
private fun Hero(look: DesignLook, label: String, value: String, modifier: Modifier, big: Boolean) {
    Column(
        modifier
            .background(look.colors.surface, MaterialTheme.shapes.large)
            .padding(14.dp),
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = look.colors.secondary)
        Text(value, fontSize = if (big) 48.sp else 36.sp, color = look.accent, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun Metric(look: DesignLook, label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .background(look.colors.surface, MaterialTheme.shapes.medium)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = look.accent, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun Nav(look: DesignLook, screen: DesignScreen) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("Dash", "Hyb", "HV", "Audio", "More").forEach { item ->
            val selected = when (screen) {
                DesignScreen.DASHBOARD -> item == "Dash"
                DesignScreen.OVERVIEW -> item == "Hyb"
                DesignScreen.BATTERY -> item == "HV"
                DesignScreen.AUDIO -> item == "Audio"
                DesignScreen.ALERTS -> item == "More"
            }
            Text(
                item,
                color = if (selected) look.accent else look.colors.secondary,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
