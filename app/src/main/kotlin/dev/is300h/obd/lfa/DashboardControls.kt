package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.BoxScope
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
    landscape: Boolean,
    alpha: Float,
    podAlpha: Float,
    actions: ClusterActions,
) {
    val fade = Modifier.graphicsLayer { this.alpha = alpha }
    AlertChip(reading.activeAlerts.size, fade.padding(start = 4.dp, top = 6.dp)) { actions.onMenu?.invoke(ClusterMenu.ALERTS) }
    if (!landscape) PageDots(ClusterMenu.DASHBOARD, fade.align(Alignment.TopCenter).padding(top = 28.dp))
    if (reading.demo || !reading.connected) {
        val spot = if (landscape) {
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = StripHeight + 4.dp)
        } else {
            Modifier.align(Alignment.BottomCenter).padding(bottom = StripHeight + PodHeight + 8.dp)
        }
        ConnectButton(if (reading.demo) "Demo" else "Not connected", spot.then(fade)) { actions.onConnect?.invoke() }
    }
    val urgent = reading.urgent
    if (urgent != null) {
        // It takes the place of the power bar in portrait, and of the clock line in landscape.
        val bar = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
        val spot = if (landscape) bar else bar.padding(bottom = StripHeight).heightIn(min = PodHeight)
        UrgentBanner(urgent, slim = landscape, spot.then(fade)) { actions.onMenu?.invoke(ClusterMenu.ALERTS) }
    } else if (!landscape) {
        val pod = Modifier.align(Alignment.BottomCenter).padding(bottom = StripHeight).fillMaxWidth().height(PodHeight)
        PowerPod(reading, pod.graphicsLayer { this.alpha = podAlpha })
    }
}
