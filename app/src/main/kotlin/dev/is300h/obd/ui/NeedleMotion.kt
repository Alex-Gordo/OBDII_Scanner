package dev.is300h.obd.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.Needle
import kotlinx.coroutines.flow.first
import kotlin.math.abs

/** Seconds between two shapes of the electric streak. */
private const val FLICKER_SEC = 0.045f

/** Needle and light trail that chase [target]. At rest no frames are requested at all. */
@Composable
internal fun rememberNeedle(target: Float): Needle {
    val needle = remember { Needle(0f) }
    val latest by rememberUpdatedState(target)
    LaunchedEffect(Unit) {
        while (true) {
            snapshotFlow { latest }.first { abs(it - needle.rpm) > 0.5f }
            chase(needle) { latest }
        }
    }
    return needle
}

private suspend fun chase(needle: Needle, target: () -> Float) {
    var velocity = 0f
    var last = 0L
    var flicker = 0f
    while (true) {
        val now = withFrameNanos { it }
        val dt = if (last == 0L) 0.016f else (now - last) / 1_000_000_000f
        last = now
        val goal = target()
        val next = LfaMath.needleSpring(needle.rpm, velocity, goal, dt)
        needle.rpm = next.first
        velocity = next.second
        needle.trail = LfaLight.trailFollow(needle.trail, needle.rpm, dt)
        flicker += dt
        if (flicker >= FLICKER_SEC) {
            flicker = 0f
            needle.flicker++
        }
        if (abs(needle.rpm - goal) < 0.5f && abs(velocity) < 1f && abs(needle.trail - goal) < 20f) {
            needle.rpm = goal
            needle.trail = goal
            return
        }
    }
}
