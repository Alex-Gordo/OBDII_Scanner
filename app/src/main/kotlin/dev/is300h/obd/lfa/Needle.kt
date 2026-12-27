package dev.is300h.obd.lfa

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/**
 * The parts of the dial that move every frame. They are read only while drawing, so a moving
 * needle repaints two canvases and does not recompose the menus and gauges around it.
 */
@Stable
class Needle(rpm: Float, trail: Float = rpm, flicker: Int = 0) {
    var rpm by mutableFloatStateOf(rpm)

    /** Rpm the light trail still reaches. Equal to [rpm] once the needle rests. */
    var trail by mutableFloatStateOf(trail)

    /** Simulated gear the needle is showing, or 0 when it shows the real engine. */
    var gear by mutableIntStateOf(0)

    /** Changes the shape of the electric streak. */
    var flicker by mutableIntStateOf(flicker)
}
