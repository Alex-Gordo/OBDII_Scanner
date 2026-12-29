package dev.is300h.obd.ui.energy

import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.unit.coerceAtMost
import kotlin.coroutines.coroutineContext
import kotlin.math.abs
import kotlin.math.exp

/** How far the wheels, the road and the power have moved. Read only while drawing, so nothing else is redone. */
@Stable
internal class EnergyMotion {
    var wheelDegrees by mutableFloatStateOf(0f)
    var road by mutableFloatStateOf(0f)
    var flow by mutableFloatStateOf(0f)
}

/** Turns the wheels with [speedKmh] and moves the power with [powerKw]. It rests while the car does. */
@Composable
internal fun rememberEnergyMotion(speedKmh: Int, powerKw: Double, flowing: Boolean): EnergyMotion {
    val motion = remember { EnergyMotion() }
    val speed by rememberUpdatedState(speedKmh.toFloat())
    val power by rememberUpdatedState(abs(powerKw).toFloat())
    LaunchedEffect(speedKmh > 0, flowing) {
        // The phone can be set to show no animations.
        if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var shown = speed
        var last = withInfiniteAnimationFrameNanos { it }
        while (speed > 0 || shown > 0.5f || flowing) {
            if (coroutineContext[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
            val now = withInfiniteAnimationFrameNanos { it }
            val dt = ((now - last) / 1e9f).coerceAtMost(0.1f)
            last = now
            shown += (speed - shown) * (dt * 3f).coerceAtMost(1f)
            // Never a full turn in a second. At true speed the spokes seem to stand still or turn backwards.
            val turns = 1f - exp(-shown / 45f)
            motion.wheelDegrees = (motion.wheelDegrees + turns * 360f * dt) % 360f
            motion.road = (motion.road + turns * 60f * dt) % 1000f
            motion.flow = (motion.flow + (14f + power.coerceAtMost(50f) * 0.8f) * dt) % 1000f
        }
    }
    return motion
}
