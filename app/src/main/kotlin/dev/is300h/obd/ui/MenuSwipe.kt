package dev.is300h.obd.ui

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import dev.is300h.obd.lfa.ClusterMenu

private val SwipeDistance = 24.dp

/** A sideways swipe steps through the menus: left for the next, right for the previous. */
internal fun Modifier.swipeMenus(menu: ClusterMenu, onMenu: (ClusterMenu) -> Unit): Modifier =
    pointerInput(menu) {
        var drag = 0f
        detectHorizontalDragGestures(
            onDragStart = { drag = 0f },
            onDragEnd = {
                val step = if (drag < -SwipeDistance.toPx()) 1 else if (drag > SwipeDistance.toPx()) -1 else 0
                ClusterMenu.entries.getOrNull(menu.ordinal + step)?.let(onMenu)
            },
            onHorizontalDrag = { _, amount -> drag += amount },
        )
    }
