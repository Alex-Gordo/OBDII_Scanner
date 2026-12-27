package dev.is300h.obd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import dev.is300h.obd.audio.Rev
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.Needle
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** Seconds between two shapes of the electric streak. */
private const val FLICKER_SEC = 0.045f

/** Light that lags a gear change. Short, so it does not flow down behind a needle that has already dropped. */
private const val SHIFT_TRAIL_SEC = 0.07f

/**
 * Needle and light trail that chase [target]. At rest no frames are requested at all. While
 * [simulated] is set, the needle reads the simulated gears on every frame, without the spring.
 */
@Composable
internal fun rememberNeedle(target: Float, simulated: (() -> Rev?)? = null): Needle {
    val needle = remember { Needle(0f) }
    val latest by rememberUpdatedState(target)
    val gears by rememberUpdatedState(simulated)
    LaunchedEffect(simulated != null) {
        if (simulated != null) chase(needle, { gears?.invoke() }) { latest }
        needle.gear = 0
        while (true) {
            snapshotFlow { latest }.first { abs(it - needle.rpm) > 0.5f }
            chase(needle, null) { latest }
        }
    }
    return needle
}

private suspend fun chase(needle: Needle, simulated: (() -> Rev?)?, target: () -> Float) {
    var velocity = 0f
    var last = 0L
    var flicker = 0f
    while (true) {
        val now = withFrameNanos { it }
        val dt = if (last == 0L) 0.016f else (now - last) / 1_000_000_000f
        last = now
        val rev = simulated?.invoke()
        val goal = rev?.rpm ?: target()
        if (rev != null) {
            velocity = 0f
            needle.rpm = LfaMath.needleSnap(needle.rpm, goal, dt)
        } else {
            val next = LfaMath.needleSpring(needle.rpm, velocity, goal, dt)
            needle.rpm = next.first
            velocity = next.second
        }
        needle.gear = rev?.gear ?: 0
        val dropping = rev != null && needle.rpm < needle.trail
        needle.trail = LfaLight.trailFollow(needle.trail, needle.rpm, dt, if (dropping) SHIFT_TRAIL_SEC else LfaLight.TRAIL_SEC)
        flicker += dt
        if (flicker >= FLICKER_SEC) {
            flicker = 0f
            needle.flicker++
        }
        if (simulated == null && abs(needle.rpm - goal) < 0.5f && abs(velocity) < 1f && abs(needle.trail - goal) < 20f) {
            needle.rpm = goal
            needle.trail = goal
            return
        }
    }
}
