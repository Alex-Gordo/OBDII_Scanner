package dev.is300h.obd.design

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color

enum class DesignDirection(
    val id: String,
    val title: String,
) {
    LEXUS_LUXURY("lexus-luxury", "Lexus Luxury"),
    RACING_TELEMETRY("racing-telemetry", "Racing Telemetry"),
    CLEAN_MATERIAL("clean-material", "Clean Material 3"),
    HYBRID_ECO("hybrid-eco", "Hybrid Eco"),
}

enum class DesignScreen(val id: String, val title: String) {
    DASHBOARD("dashboard", "Dashboard"),
    OVERVIEW("hybrid-overview", "Hybrid overview"),
    BATTERY("battery-health", "Battery health"),
    AUDIO("audio-tuning", "Audio tuning"),
    ALERTS("alerts", "Alerts"),
}

data class DesignLook(
    val direction: DesignDirection,
    val colors: ColorScheme,
    val typography: Typography,
    val shapes: Shapes,
    val accent: Color,
    val gauge: Color,
    val warning: Color,
    val cardRadiusHint: String,
)

object DesignLooks {
    val all: List<DesignLook> = listOf(luxury(), racing(), material(), eco())
}
