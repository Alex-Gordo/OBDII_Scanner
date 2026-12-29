package dev.is300h.obd.lfa

import androidx.compose.ui.graphics.Color

/** What the engine sound does now. When it is on but silent, [label] says why. */
enum class SoundStatus(val label: String, internal val tint: Color) {
    OFF("Off", Muted),
    ON("On", EvGreen),
    MOVING("Parked only", Amber),
    PAUSED("Paused", Amber),
    NO_VOLUME("Volume 0", Amber),
    NO_DATA("No car data", Amber),
    ENGINE_OFF("Engine off", Amber),
}
