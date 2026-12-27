package dev.is300h.obd.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import dev.is300h.obd.lfa.LocalClusterFont

private val Display = FontFamily(Font("saira_display.ttf", FontWeight.Bold))

/** Gives desktop renders the same display font the app loads from its resources. */
@Composable
fun WithClusterFont(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalClusterFont provides Display, content = content)
