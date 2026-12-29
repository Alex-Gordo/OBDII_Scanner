package dev.is300h.obd.lfa

import androidx.compose.runtime.Composable

/** Switches the engine sound with a tap. A long press opens its settings. */
@Composable
internal fun SoundButton(status: SoundStatus, actions: ClusterActions) = DialKey(
    if (status == SoundStatus.ON) LfaIcon.SOUND else LfaIcon.SOUND_OFF, "Sound",
    // A reason for the silence needs the room, and the speaker already says what it is about.
    label = "SOUND".takeIf { status == SoundStatus.ON || status == SoundStatus.OFF }, status.label, status.tint,
    tapLabel = when (status) {
        SoundStatus.OFF -> "Turn on"
        SoundStatus.PAUSED -> "Play again"
        else -> "Turn off"
    },
    holdLabel = "Engine sound settings",
    onHold = { actions.onMenu?.invoke(ClusterMenu.SETTINGS) },
) { actions.onSound?.invoke(status == SoundStatus.OFF || status == SoundStatus.PAUSED) }
