package dev.is300h.obd.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun luxury(): DesignLook {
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

internal fun racing(): DesignLook {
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
