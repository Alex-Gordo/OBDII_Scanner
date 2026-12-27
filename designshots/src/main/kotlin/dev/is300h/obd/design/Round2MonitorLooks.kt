package dev.is300h.obd.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

internal fun energy() = Round2Look(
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

internal fun glass() = Round2Look(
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

internal fun light() = Round2Look(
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
