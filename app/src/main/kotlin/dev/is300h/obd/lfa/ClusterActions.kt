package dev.is300h.obd.lfa

import androidx.compose.runtime.Composable

/** What the menu can ask the host to do. Null handlers leave the control inert, for stills. */
class ClusterActions(
    val onMenu: ((ClusterMenu) -> Unit)? = null,
    val onConnect: (() -> Unit)? = null,
    val onSettings: (() -> Unit)? = null,
    val onBatteryTest: (() -> Unit)? = null,
    val onFaultCheck: (() -> Unit)? = null,
    val onAudio: (() -> Unit)? = null,
    val onStats: (() -> Unit)? = null,
    val onSensors: (() -> Unit)? = null,
    val onCarTest: (() -> Unit)? = null,
    val onSport: ((Boolean) -> Unit)? = null,
    /** Switches the engine sound. */
    val onSound: ((Boolean) -> Unit)? = null,
    /** Shows another page of the driving info. */
    val onInfo: ((InfoPage) -> Unit)? = null,
    /** Extra controls shown inside the open Settings row. */
    val settingsExtra: (@Composable () -> Unit)? = null,
)
