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
 * The dial has something to show. The made-up drive before the first car, a car that is off, and a link that
 * was lost long ago do not count, so a phone that was left on the dial still goes dark. Auto-start goes on trying without end.
 */
internal val ObdUiState.dialNeedsScreen: Boolean
    get() = keepScreenOn && when {
        linkLost -> driveMayGoOn
        connectedName != null -> !carOff
        else -> connecting
    }
