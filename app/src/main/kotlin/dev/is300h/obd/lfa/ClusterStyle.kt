package dev.is300h.obd.lfa

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

/** Slanted display face for the numerals and the speed. The host supplies it, since font loading differs per platform. */
val LocalClusterFont = staticCompositionLocalOf<FontFamily> { FontFamily.SansSerif }

/** All digits take the same room, so a changing number does not shake. */
internal const val EQUAL_DIGITS = "tnum"

internal val Ice = Color(0xFF63C3F5)
internal val Heat = Color(0xFFFF9A2E)
internal val Hot = Color(0xFFFF3B24)
internal val EvGreen = Color(0xFF5BE36B)
/** Electric driving and the eco part of the power bar. */
internal val PodGreen = Color(0xFF7FE07A)
internal val Amber = Color(0xFFFFA319)
internal val Silver = Color(0xFFF1F4F6)
internal val Muted = Color(0xFF8D959D)
internal val Face = Color(0xFF07090C)

// Dial radii, in bezel radii.
internal const val BEZEL_IN = 0.858f
internal const val TICK_OUT = 0.845f
internal const val BAND_OUT = 0.765f
internal const val BAND_IN = 0.555f
internal const val NUMERAL_R = 0.672f

/** Nothing that moves with rpm is painted inside this radius, so the readouts stay legible. */
internal const val READOUT_R = 0.40f
