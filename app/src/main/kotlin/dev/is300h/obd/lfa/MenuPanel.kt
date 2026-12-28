package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import kotlin.math.roundToInt

/** What the menu can ask the host to do. Null handlers leave the control inert, for stills. */
class ClusterActions(
    val onMenu: ((ClusterMenu) -> Unit)? = null,
    val onConnect: (() -> Unit)? = null,
    val onClassic: (() -> Unit)? = null,
    val onBatteryTest: (() -> Unit)? = null,
    val onFaultCheck: (() -> Unit)? = null,
    val onAudio: (() -> Unit)? = null,
    val onSport: ((Boolean) -> Unit)? = null,
    /** Extra controls shown inside the open Settings row. */
    val settingsExtra: (@Composable () -> Unit)? = null,
)

/** Landscape menu: one list. The chosen row opens in place; the other rows keep a live value on the right. */
@Composable
internal fun MenuPanel(
    reading: ClusterReading,
    menu: ClusterMenu,
    sport: Boolean,
    actions: ClusterActions,
    modifier: Modifier,
) {
    val scroll = rememberScrollState()
    val rowPx = with(LocalDensity.current) { RowHeight.toPx() }
    LaunchedEffect(menu) {
        // Keep the open row near the top, with its neighbour above still visible.
        scroll.animateScrollTo(((menu.ordinal - 1).coerceAtLeast(0) * rowPx).roundToInt())
    }
    Column(
        modifier
            .drawBehind { drawPanel(landscape = true) }
            .padding(end = 26.dp),
    ) {
        Text(
            "Menu",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 10.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(scroll)) {
            ClusterMenu.entries.forEach { item ->
                val open = item == menu
                MenuRow(menuIcon(item), item.title, summary(item, reading), open) { actions.onMenu?.invoke(item) }
                if (open) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .background(Brush.horizontalGradient(listOf(Color(0xFF13181E), Color(0x0013181E))))
                            .padding(start = 20.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                    ) { MenuBody(reading, item, sport, actions) }
                }
            }
            ConnectionRow(reading, actions)
        }
    }
}

@Composable
internal fun ConnectionRow(reading: ClusterReading, actions: ClusterActions, inset: Dp = 20.dp) = MenuRow(
    LfaIcon.LINK,
    if (reading.demo || !reading.connected) "Connect a car" else "Connection",
    if (reading.demo) "Demo" else if (!reading.connected) "Not connected" else reading.profile,
    open = false,
    inset = inset,
) { actions.onConnect?.invoke() }

internal fun summary(item: ClusterMenu, reading: ClusterReading): String = when (item) {
    ClusterMenu.DASHBOARD, ClusterMenu.SETTINGS -> ""
    ClusterMenu.HYBRID -> if (reading.ev) "EV" else "${reading.rpmText} r/min"
    ClusterMenu.BATTERY -> "${reading.soc?.roundToInt().orDash()}%"
    ClusterMenu.AUDIO -> if (reading.audio.sound == null) "" else "RTA"
    ClusterMenu.ALERTS -> reading.activeAlerts.size.toString()
    ClusterMenu.TRIP -> "${reading.tripKm?.roundToInt().orDash()} km"
}
