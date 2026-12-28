package dev.is300h.obd.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first

private val SwipeDistance = 40.dp

/** The pages with a tab, after the dial, which is the first one. */
internal val TabPages = listOf(AppScreen.OVERVIEW to "Hybrid", AppScreen.HYBRID to "Battery", AppScreen.TRIP to "Trip", AppScreen.MORE to "Tools")

/** A sideways swipe is the same as a tap on the next tab, or on the one before. */
@Composable
internal fun Modifier.swipeTabs(from: AppScreen?, onDial: () -> Unit, onPage: (AppScreen) -> Unit): Modifier {
    val step by rememberUpdatedState { by: Int ->
        val at = TabPages.indexOfFirst { it.first == from }
        // A tool lies outside the row of tabs. Only Back and the tabs leave it.
        if (from == null || at >= 0) {
            val to = at + by
            if (to in TabPages.indices) onPage(TabPages[to].first) else if (to == -1) onDial()
        }
    }
    return pointerInput(Unit) {
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = { if (drag < -SwipeDistance.toPx()) step(1) else if (drag > SwipeDistance.toPx()) step(-1) },
            onHorizontalDrag = { _, amount -> drag += amount },
        )
    }
}

/** Slides in from the side of its tab, [side] 1 for the right, when it comes on screen. */
@Composable
internal fun Modifier.arrive(side: Int): Modifier {
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(320)) }
    return graphicsLayer {
        alpha = shown.value
        translationX = (1f - shown.value) * size.width / 3f * side
    }
}
