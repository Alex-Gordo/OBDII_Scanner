package dev.is300h.obd.design

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun material(): DesignLook = DesignLook(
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

internal fun eco(): DesignLook = DesignLook(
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
