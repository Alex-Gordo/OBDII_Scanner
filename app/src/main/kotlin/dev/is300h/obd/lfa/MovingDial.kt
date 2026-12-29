package dev.is300h.obd.lfa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/** The dial at its [place]. A tap moves it aside for the details, and back. */
@Composable
internal fun MovingDial(
    reading: ClusterReading,
    pose: ClusterPose,
    needle: Needle,
    place: DialPlace,
    showMode: Boolean,
    open: Boolean,
    actions: ClusterActions,
) = Box(
    Modifier
        .offset { IntOffset((place.center.x - place.radius).roundToInt(), (place.center.y - place.radius).roundToInt()) }
        .size(with(LocalDensity.current) { (place.radius * 2f).toDp() })
        .clickable(remember { MutableInteractionSource() }, indication = null, onClickLabel = if (open) "Close the details" else "Show details") {
            actions.onMenu?.invoke(if (open) ClusterMenu.DASHBOARD else ClusterMenu.HYBRID)
        },
) { Dial(reading, pose, needle, showMode, Modifier.fillMaxSize()) }
