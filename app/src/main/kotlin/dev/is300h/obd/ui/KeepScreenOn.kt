package dev.is300h.obd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView

/** The phone does not turn its screen off while this is shown. */
@Composable
internal fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

/**
 * The dial has something to show. The made-up drive before the first car and a car that is off do not count,
 * so a phone that was left on the dial still goes dark.
 */
internal val ObdUiState.dialNeedsScreen: Boolean
    get() = keepScreenOn && (waitingForCar || (connectedName != null && !carOff))
