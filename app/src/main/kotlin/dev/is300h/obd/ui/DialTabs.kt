package dev.is300h.obd.ui

import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import dev.is300h.obd.ui.screens.ClassicRail
import dev.is300h.obd.ui.screens.ClassicTabs
import kotlinx.coroutines.delay

private const val TABS_STAY_MS = 5_000L

/**
 * The dial with the tabs of every page: at the foot, or down the left side of a phone on its side.
 * They leave after a moment, so the dial has the screen to itself, and any touch brings them back.
 */
@Composable
internal fun WithTabs(onDial: () -> Unit, onPage: (AppScreen) -> Unit, dial: @Composable () -> Unit) {
    var touches by remember { mutableIntStateOf(0) }
    var shown by remember { mutableStateOf(true) }
    val spoken = LocalContext.current.getSystemService(AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
    LaunchedEffect(touches, spoken) {
        shown = true
        delay(TABS_STAY_MS)
        // Someone who listens to the screen has to find the tabs at any time.
        shown = spoken
    }
    val whole = Modifier.fillMaxSize().background(Color.Black).windowInsetsPadding(WindowInsets.safeDrawing).pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            touches++
        }
    }
    val place = Modifier.swipeTabs(null, onDial, onPage).arrive(-1)
    if (LocalConfiguration.current.screenHeightDp < 480) {
        Row(whole) {
            AnimatedVisibility(shown, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) { ClassicRail(null, onDial, onPage) }
            Box(place.weight(1f)) { dial() }
        }
    } else {
        Column(whole) {
            Box(place.weight(1f)) { dial() }
            AnimatedVisibility(shown, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) { ClassicTabs(null, onDial, onPage) }
        }
    }
}
