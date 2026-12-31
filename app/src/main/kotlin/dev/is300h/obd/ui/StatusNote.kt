package dev.is300h.obd.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Silver
import kotlinx.coroutines.delay

private const val NOTE_STAYS_MS = 8_000L

/** The app is trying to reach a car, now or again in a moment. */
internal val ObdUiState.waitingForCar: Boolean
    get() = connecting || (linkLost && reconnecting)

/** No connection is open or on its way, so no trip is running and nothing uses the settings. */
internal val ObdUiState.canRestore: Boolean
    get() = connectedName == null && !waitingForCar

/**
 * What just happened, such as a saved file or a failed reading. It leaves by itself or with a tap.
 * The header already names a good connection and a running try, and the Connect page shows the message all the time.
 */
@Composable
internal fun StatusNote(state: ObdUiState, modifier: Modifier) {
    var seen by rememberSaveable { mutableStateOf(state.status) }
    LaunchedEffect(state.status) {
        delay(NOTE_STAYS_MS)
        seen = state.status
    }
    val news = state.status != seen && state.status.isNotBlank() && !state.waitingForCar &&
        !state.status.startsWith("Connected") && state.screen != AppScreen.CONNECT
    AnimatedVisibility(news, modifier, enter = fadeIn(), exit = fadeOut()) {
        val shape = RoundedCornerShape(10.dp)
        Text(
            state.status, color = Silver, fontSize = 14.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(12.dp).clip(shape).clickable { seen = state.status }.background(Color(0xFF1C2329)).border(1.dp, Color(0xFF454E57), shape)
                .padding(horizontal = 14.dp, vertical = 10.dp).semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
