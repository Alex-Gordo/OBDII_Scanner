package dev.is300h.obd.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp

enum class Round2Direction(val id: String, val title: String) {
    FSPORT("fsport-cluster", "F-Sport Cluster"),
    CLASSIC("classic-analog", "Classic Analog"),
    TELEMETRY("telemetry-pro", "Telemetry Pro"),
    ENERGY("hybrid-energy", "Hybrid Energy Monitor"),
    GLASS("glass-cockpit", "Glass Cockpit"),
    LIGHT("minimal-pro-light", "Minimal Pro Light"),
}

enum class Round2Screen(val id: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    OVERVIEW("hybrid-overview", "Hybrid overview"),
    BATTERY("battery-health", "Battery health"),
    AUDIO("audio-tuning", "Audio tuning"),
    ALERTS("alerts", "Alerts"),
}

enum class GaugeStyle { RING, DIAL, ARC }

data class Round2Look(
    val direction: Round2Direction,
    val background: Color,
    val surface: Color,
    val text: Color,
    val muted: Color,
    val accent: Color,
    val secondary: Color,
    val warning: Color,
    val danger: Color,
    val ok: Color,
    val gaugeStyle: GaugeStyle,
    val font: FontFamily,
    val radius: Dp,
    val light: Boolean,
)

object Round2Looks {
    val all = listOf(fsport(), classic(), telemetry(), energy(), glass(), light())
}
