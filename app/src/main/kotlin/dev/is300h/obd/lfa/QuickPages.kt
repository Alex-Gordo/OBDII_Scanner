package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** One dot per page beside the dial. They show that a sideways swipe leads somewhere. */
@Composable
internal fun PageDots(menu: ClusterMenu, modifier: Modifier = Modifier) = Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    ClusterMenu.entries.forEach { Box(Modifier.size(5.dp).background(if (it == menu) Ice else Line, CircleShape)) }
}

/** The name of the open page, with a step to the page on either side. */
@Composable
internal fun QuickHeader(menu: ClusterMenu, actions: ClusterActions) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
) {
    Step(ClusterMenu.entries.getOrNull(menu.ordinal - 1), forward = false, actions)
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(menu.title, color = Silver, fontSize = 18.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold)
        PageDots(menu)
    }
    Step(ClusterMenu.entries.getOrNull(menu.ordinal + 1), forward = true, actions)
}

@Composable
private fun Step(to: ClusterMenu?, forward: Boolean, actions: ClusterActions) {
    if (to == null) return Box(Modifier.size(48.dp)) {}
    val name = if (to == ClusterMenu.DASHBOARD) "Close" else to.title
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable { actions.onMenu?.invoke(to) }.semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) { LfaGlyph(LfaIcon.BACK, Muted, Modifier.graphicsLayer { scaleX = if (forward) -1f else 1f }, size = 20.dp) }
}
