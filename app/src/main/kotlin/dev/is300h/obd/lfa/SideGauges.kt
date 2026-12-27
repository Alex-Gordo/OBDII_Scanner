package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import kotlin.math.roundToInt

/** Where the four side arcs sit: [arcRadius] in bezel radii, [offset] turns them toward the corners. */
internal data class GaugeLayout(val arcRadius: Float, val offset: Float, val sweep: Float)

internal data class SideGauge(
    val icon: LfaIcon,
    val fraction: Float?,
    val value: String,
    val unit: String,
    /** Angle from the horizontal, positive is up. */
    val upper: Boolean,
    val left: Boolean,
    val warn: Color?,
    /** The red mark sits at the full end for heat, and at the empty end for everything else. */
    val redAtFull: Boolean = false,
)

@Composable
internal fun SideGauges(
    reading: ClusterReading,
    center: Offset,
    radius: Float,
    layout: GaugeLayout,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer(cacheSize = 16)
    val gauges = listOf(
        SideGauge(
            LfaIcon.COOLANT, reading.coolantC?.let { (it - 40f) / 80f }, reading.coolantC?.roundToInt().orDash(), "°C",
            upper = true, left = true, warn = Hot.takeIf { reading.coolantLamp }, redAtFull = true,
        ),
        SideGauge(
            LfaIcon.FUEL, reading.fuelPct?.let { it / 100f }, reading.fuelPct?.roundToInt().orDash(), "%",
            upper = false, left = true, warn = Amber.takeIf { (reading.fuelPct ?: 100f) < 12f },
        ),
        SideGauge(
            LfaIcon.HV_BATTERY, reading.soc?.let { it / 100f }, reading.soc?.roundToInt().orDash(), "%",
            upper = true, left = false, warn = null,
        ),
        SideGauge(
            LfaIcon.CAR_BATTERY, reading.volts?.let { (it - 11f) / 4f }, reading.volts?.let { "%.1f".format(it) } ?: "—", " V",
            upper = false, left = false, warn = Amber.takeIf { reading.batteryLamp },
        ),
    )
    val names = listOf("Coolant", "Fuel", "Hybrid battery", "12 volt battery")
    val spoken = gauges.zip(names) { gauge, name -> "$name ${gauge.value}${if (gauge.value == "—") "" else gauge.unit}" }.joinToString()
    Canvas(modifier.fillMaxSize().semantics { contentDescription = spoken }) {
        gauges.forEach { drawSideGauge(it, center, radius, layout, alpha, measurer) }
    }
}
