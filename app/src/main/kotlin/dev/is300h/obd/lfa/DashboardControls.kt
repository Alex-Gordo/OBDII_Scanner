package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

/** What the dashboard shows around the dial while no menu is open. */
@Composable
internal fun BoxScope.DashboardControls(
    reading: ClusterReading,
    pose: ClusterPose,
    landscape: Boolean,
    alpha: Float,
    podAlpha: Float,
    actions: ClusterActions,
) {
    val fade = Modifier.graphicsLayer { this.alpha = alpha }
    AlertChip(reading.activeAlerts.size, fade.padding(start = 4.dp, top = 6.dp)) { actions.onMenu?.invoke(ClusterMenu.ALERTS) }
    // The buttons stand on whatever is below them, so a taller urgent bar lifts them instead of covering them.
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        Row(fade.fillMaxWidth().padding(horizontal = 8.dp)) {
            // On its side the dial is on the left, so both stand under the driving info.
            if (!landscape) SoundButton(pose.sound, actions)
            Spacer(Modifier.weight(1f))
            ConnectButton(reading, actions)
            if (landscape) SoundButton(pose.sound, actions)
        }
        val urgent = reading.urgent
        if (urgent != null) {
            // It takes the place of the clock panel in portrait, and of the clock line in landscape.
            val spot = Modifier.fillMaxWidth().then(if (landscape) Modifier else Modifier.heightIn(min = PodHeight))
            UrgentBanner(urgent, slim = landscape, spot.then(fade)) { actions.onMenu?.invoke(ClusterMenu.ALERTS) }
        } else if (!landscape) {
            InfoPod(reading, pose.info, actions, Modifier.fillMaxWidth().height(PodHeight).graphicsLayer { this.alpha = podAlpha })
        }
        // The clock line has its own place.
        if (!landscape || urgent == null) Spacer(Modifier.height(StripHeight))
    }
}
