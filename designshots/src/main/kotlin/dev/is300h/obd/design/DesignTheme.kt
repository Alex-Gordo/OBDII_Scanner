package dev.is300h.obd.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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

    fun luxury(): DesignLook {
        val champagne = Color(0xFFD7C4A3)
        val silver = Color(0xFFC5CDD6)
        return DesignLook(
            direction = DesignDirection.LEXUS_LUXURY,
            colors = darkColorScheme(
                primary = champagne,
                onPrimary = Color(0xFF1A140C),
                secondary = silver,
                background = Color(0xFF070B12),
                surface = Color(0xFF101826),
                surfaceVariant = Color(0xFF182233),
                onBackground = Color(0xFFE7E1D6),
                onSurface = Color(0xFFE7E1D6),
                outline = Color(0xFF3A4658),
                error = Color(0xFFE0A0A0),
            ),
            typography = Typography(
                headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 28.sp, letterSpacing = 0.4.sp),
                titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Medium, fontSize = 18.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 13.sp, letterSpacing = 1.2.sp),
            ),
            shapes = Shapes(
                small = RoundedCornerShape(4.dp),
                medium = RoundedCornerShape(8.dp),
                large = RoundedCornerShape(12.dp),
            ),
            accent = champagne,
            gauge = silver,
            warning = Color(0xFFE0B15A),
            cardRadiusHint = "tight",
        )
    }

    fun racing(): DesignLook {
        val amber = Color(0xFFFFB000)
        val cyan = Color(0xFF39F3FF)
        return DesignLook(
            direction = DesignDirection.RACING_TELEMETRY,
            colors = darkColorScheme(
                primary = amber,
                onPrimary = Color.Black,
                secondary = cyan,
                background = Color(0xFF050505),
                surface = Color(0xFF121212),
                surfaceVariant = Color(0xFF1C1C1C),
                onBackground = Color(0xFFF4F4F4),
                onSurface = Color(0xFFF4F4F4),
                outline = Color(0xFF3A3A3A),
                error = Color(0xFFFF4D4D),
            ),
            typography = Typography(
                headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 34.sp, letterSpacing = (-0.5).sp),
                titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 16.sp, letterSpacing = 1.4.sp),
                bodyMedium = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                labelLarge = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp),
            ),
            shapes = Shapes(
                small = RoundedCornerShape(0.dp),
                medium = RoundedCornerShape(2.dp),
                large = RoundedCornerShape(2.dp),
            ),
            accent = amber,
            gauge = cyan,
            warning = Color(0xFFFF4D4D),
            cardRadiusHint = "square",
        )
    }

    fun material(): DesignLook = DesignLook(
        direction = DesignDirection.CLEAN_MATERIAL,
        colors = lightColorScheme(
            primary = Color(0xFF3F5F8A),
            onPrimary = Color.White,
            secondary = Color(0xFF5C6B7A),
            background = Color(0xFFF6F7F9),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE7ECF2),
            onBackground = Color(0xFF1B1F24),
            onSurface = Color(0xFF1B1F24),
            outline = Color(0xFFC5CED8),
            error = Color(0xFFB3261E),
        ),
        typography = Typography(),
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(24.dp),
        ),
        accent = Color(0xFF3F5F8A),
        gauge = Color(0xFF3F5F8A),
        warning = Color(0xFFB3261E),
        cardRadiusHint = "soft",
    )

    fun eco(): DesignLook = DesignLook(
        direction = DesignDirection.HYBRID_ECO,
        colors = lightColorScheme(
            primary = Color(0xFF1F7A5C),
            onPrimary = Color.White,
            secondary = Color(0xFF3D7EA6),
            background = Color(0xFFF3F8F5),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFDCEEE6),
            onBackground = Color(0xFF163028),
            onSurface = Color(0xFF163028),
            outline = Color(0xFFB7D2C6),
            error = Color(0xFFB85C38),
        ),
        typography = Typography(
            headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp),
            titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 18.sp),
            bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
        ),
        shapes = Shapes(
            small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp),
            large = RoundedCornerShape(28.dp),
        ),
        accent = Color(0xFF1F7A5C),
        gauge = Color(0xFF3D7EA6),
        warning = Color(0xFFB85C38),
        cardRadiusHint = "round",
    )
}
