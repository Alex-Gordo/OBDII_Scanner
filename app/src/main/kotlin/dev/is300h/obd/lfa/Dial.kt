package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import dev.is300h.obd.cluster.LfaStartup

/**
 * The dial in three layers. The bezel, face, and ticks are cached offscreen because they never
 * change. The light and needle repaint every frame. The readouts repaint when a value changes.
 */
@Composable
internal fun Dial(reading: ClusterReading, pose: ClusterPose, needle: Needle, showMode: Boolean, modifier: Modifier) {
    val measurer = rememberTextMeasurer(cacheSize = 48)
    val font = LocalClusterFont.current
    val join = LfaStartup.ringJoin(pose.startup)
    val sport = pose.sport
    Canvas(
        modifier.graphicsLayer {
            alpha = join
            compositingStrategy = CompositingStrategy.Offscreen
        },
    ) {
        val r = size.minDimension / 2f
        drawBezel(center, r)
        drawFace(center, r, sport)
        drawTicks(center, r)
    }
    val resting = needle.gear == 0 && (reading.ev && pose.startup >= 0.98f || !reading.rpmKnown)
    Canvas(modifier) {
        val r = size.minDimension / 2f
        drawStartupDots(center, r, pose.startup, join)
        if (join <= 0.02f) return@Canvas
        drawTrail(center, r, needle.rpm, needle.trail, sport, join)
        drawStreak(center, r, needle, sport, join)
        drawNumerals(center, r, measurer, font, join)
        drawNeedle(center, r, needle.rpm, sport, alpha = join * if (resting) 0.35f else 1f)
    }
    // The reading keeps the real revs, which do not belong to a simulated gear.
    val revs = if (needle.gear == 0) "${reading.rpmText} r/min" else "simulated engine"
    val spoken = "${reading.speedText} km/h, $revs, gear ${reading.gear}"
    Canvas(modifier.semantics { contentDescription = spoken }) {
        val r = size.minDimension / 2f
        drawReadouts(reading, center, r, measurer, font, showMode, LfaStartup.dotReveal(pose.startup, 0))
    }
}
