package dev.is300h.obd.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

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

    fun fsport() = Round2Look(
        Round2Direction.FSPORT,
        background = Color(0xFF05070C),
        surface = Color(0xFF121722),
        text = Color(0xFFF3F0E8),
        muted = Color(0xFF9AA3B2),
        accent = Color(0xFFE10600),
        secondary = Color(0xFFD8D2C4),
        warning = Color(0xFFE0A100),
        danger = Color(0xFFFF3B30),
        ok = Color(0xFF7DCEA0),
        gaugeStyle = GaugeStyle.RING,
        font = FontFamily.SansSerif,
        radius = 10.dp,
        light = false,
    )

    fun classic() = Round2Look(
        Round2Direction.CLASSIC,
        background = Color(0xFF1A120C),
        surface = Color(0xFF2A2118),
        text = Color(0xFFF6E7C1),
        muted = Color(0xFFC2B08A),
        accent = Color(0xFFE8C872),
        secondary = Color(0xFFD9D3C5),
        warning = Color(0xFFE0A100),
        danger = Color(0xFFD64545),
        ok = Color(0xFF8FCB9B),
        gaugeStyle = GaugeStyle.DIAL,
        font = FontFamily.Serif,
        radius = 8.dp,
        light = false,
    )

    fun telemetry() = Round2Look(
        Round2Direction.TELEMETRY,
        background = Color(0xFF07090C),
        surface = Color(0xFF141A22),
        text = Color(0xFFE8EEF5),
        muted = Color(0xFF8FA0B3),
        accent = Color(0xFFFFB000),
        secondary = Color(0xFF3DDCFF),
        warning = Color(0xFFFFB000),
        danger = Color(0xFFFF4D4D),
        ok = Color(0xFF5CFFB0),
        gaugeStyle = GaugeStyle.ARC,
        font = FontFamily.Monospace,
        radius = 2.dp,
        light = false,
    )

    fun energy() = Round2Look(
        Round2Direction.ENERGY,
        background = Color(0xFF07140F),
        surface = Color(0xFF10241C),
        text = Color(0xFFE7F6EE),
        muted = Color(0xFF9BB8AA),
        accent = Color(0xFF3DDC97),
        secondary = Color(0xFF5EB1FF),
        warning = Color(0xFFF0C14A),
        danger = Color(0xFFFF6B4A),
        ok = Color(0xFF3DDC97),
        gaugeStyle = GaugeStyle.ARC,
        font = FontFamily.SansSerif,
        radius = 16.dp,
        light = false,
    )

    fun glass() = Round2Look(
        Round2Direction.GLASS,
        background = Color(0xFF081018),
        surface = Color(0xFF12202C),
        text = Color(0xFFE6F2FA),
        muted = Color(0xFF8AA4B5),
        accent = Color(0xFF7FDBFF),
        secondary = Color(0xFFB8F2E6),
        warning = Color(0xFFFFC857),
        danger = Color(0xFFFF6B6B),
        ok = Color(0xFF7DFFB3),
        gaugeStyle = GaugeStyle.ARC,
        font = FontFamily.SansSerif,
        radius = 6.dp,
        light = false,
    )

    fun light() = Round2Look(
        Round2Direction.LIGHT,
        background = Color(0xFFF4F6F8),
        surface = Color(0xFFFFFFFF),
        text = Color(0xFF1A1F24),
        muted = Color(0xFF5C6770),
        accent = Color(0xFF0B57D0),
        secondary = Color(0xFF0F7B6C),
        warning = Color(0xFFB06000),
        danger = Color(0xFFB3261E),
        ok = Color(0xFF0F7B6C),
        gaugeStyle = GaugeStyle.DIAL,
        font = FontFamily.SansSerif,
        radius = 12.dp,
        light = true,
    )
}
