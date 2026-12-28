package dev.is300h.obd.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import dev.is300h.obd.ui.screens.ClassicRail
import dev.is300h.obd.ui.screens.ClassicTabs

/** The dial with the tabs of every page: at the foot, or down the left side of a phone on its side. */
@Composable
internal fun WithTabs(onDial: () -> Unit, onPage: (AppScreen) -> Unit, dial: @Composable () -> Unit) {
    val whole = Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing)
    if (LocalConfiguration.current.screenHeightDp < 480) {
        Row(whole) {
            ClassicRail(null, onDial, onPage)
            Box(Modifier.weight(1f)) { dial() }
        }
    } else {
        Column(whole) {
            Box(Modifier.weight(1f)) { dial() }
            ClassicTabs(null, onDial, onPage)
        }
    }
}
