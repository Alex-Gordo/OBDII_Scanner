package dev.is300h.obd.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.Card
import dev.is300h.obd.lfa.Hot
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.Line
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver

private val OnIce = Color(0xFF06131B)
private val Panel = Color(0xFF0E1216)
private val Raised = Color(0xFF2B3138)

/** The dial's colours, for every standard control in the app. */
internal val DialColors = darkColorScheme(
    primary = Ice, onPrimary = OnIce, primaryContainer = Color(0xFF12303F), onPrimaryContainer = Color.White,
    secondary = Silver, onSecondary = OnIce, secondaryContainer = Raised, onSecondaryContainer = Color.White,
    tertiary = Amber, onTertiary = OnIce,
    error = Hot, onError = Color.Black,
    background = Color.Black, onBackground = Silver,
    surface = Panel, onSurface = Silver, surfaceVariant = Raised, onSurfaceVariant = Muted,
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Panel, surfaceContainer = Card,
    surfaceContainerHigh = Card, surfaceContainerHighest = Card,
    outline = Color(0xFF6B747D), outlineVariant = Line,
)
