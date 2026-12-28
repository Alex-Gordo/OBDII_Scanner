package dev.is300h.obd.ui

import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * The dial is always black, also when the phone uses its light theme. Without this
 * the clock at the top is black on black, and the navigation buttons sit on a white bar.
 */
@Composable
internal fun SystemBars(onDial: Boolean) {
    val activity = LocalActivity.current as? ComponentActivity ?: return
    LaunchedEffect(onDial, isSystemInDarkTheme()) {
        if (onDial) {
            val dark = SystemBarStyle.dark(Color.TRANSPARENT)
            activity.enableEdgeToEdge(statusBarStyle = dark, navigationBarStyle = dark)
        } else {
            activity.enableEdgeToEdge()
        }
    }
}
