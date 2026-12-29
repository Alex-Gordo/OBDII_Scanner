package dev.is300h.obd.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import dev.is300h.obd.lfa.EQUAL_DIGITS
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Muted

private fun type(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, fontFeatureSettings = EQUAL_DIGITS)

/** The text sizes of the dial's menus. Small text is quiet by default. */
internal val DialType = Typography(
    headlineMedium = type(22, 28, FontWeight.SemiBold),
    titleLarge = type(21, 26, FontWeight.SemiBold),
    titleMedium = type(17, 22, FontWeight.SemiBold),
    titleSmall = type(15, 20, FontWeight.SemiBold),
    bodyLarge = type(15, 20),
    bodyMedium = type(14, 19),
    bodySmall = type(13, 18).copy(color = Muted),
    labelLarge = type(15, 20, FontWeight.Medium),
    labelMedium = type(12, 16, FontWeight.SemiBold),
)
