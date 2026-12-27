package dev.is300h.obd.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

internal fun fsport() = Round2Look(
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

internal fun classic() = Round2Look(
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

internal fun telemetry() = Round2Look(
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
