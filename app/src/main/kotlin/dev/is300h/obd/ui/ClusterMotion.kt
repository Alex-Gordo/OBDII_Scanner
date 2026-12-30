package dev.is300h.obd.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import dev.is300h.obd.cluster.LfaSlide
import dev.is300h.obd.cluster.LfaStartup
import dev.is300h.obd.lfa.ClusterMenu
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

/** The demo drive needs no more than this; the needle spring fills in the frames between. */
private const val DEMO_STEP_MS = 100L

/** Start-up show from 0 to 1. It plays once per app start, not on every return to the dial. */
@Composable
internal fun rememberStartup(viewModel: ObdViewModel): State<Float> {
    val startup = remember { Animatable(if (viewModel.lfaStartupPlayed) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (startup.value >= 1f) return@LaunchedEffect
        startup.animateTo(1f, tween(LfaStartup.DURATION_MS, easing = LinearEasing))
        viewModel.markLfaStartupPlayed()
    }
    return startup.asState()
}

/** Slide of the dial, 0 on the dashboard and 1 beside an open menu, on the video's bouncy spring. */
@Composable
internal fun rememberMenuSlide(menu: ClusterMenu): State<Float> {
    val opening = menu != ClusterMenu.DASHBOARD
    val slide = remember { mutableFloatStateOf(if (opening) 1f else 0f) }
    LaunchedEffect(opening) {
        val from = slide.floatValue
        val to = if (opening) 1f else 0f
        if (from == to) return@LaunchedEffect
        val start = withFrameNanos { it }
        while (true) {
            val elapsed = (withFrameNanos { it } - start) / 1_000_000f
            if (elapsed >= LfaSlide.settledMs()) break
            slide.floatValue = from + (to - from) * LfaSlide.out(elapsed)
        }
        slide.floatValue = to
    }
    return slide
}

/** Seconds into the demo drive. Stands still while [running] is false. */
@Composable
internal fun rememberDemoSeconds(running: Boolean): State<Float> = produceState(0f, running) {
    while (running) {
        delay(DEMO_STEP_MS)
        value += DEMO_STEP_MS / 1000f
    }
}

@Composable
internal fun rememberClock(): State<String> = produceState(deviceClock()) {
    while (true) {
        delay(1_000)
        value = deviceClock()
    }
}

/** Such as Tue 29 Dec. Worked out again only when the [clock] moves on. */
@Composable
internal fun deviceDate(clock: String): String = remember(clock) { time("EEE d MMM", System.currentTimeMillis()) }

private fun deviceClock(): String {
    val now = Calendar.getInstance()
    return String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
}
