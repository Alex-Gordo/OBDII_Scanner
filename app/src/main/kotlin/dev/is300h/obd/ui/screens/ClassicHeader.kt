package dev.is300h.obd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.waitingForCar

/** What this page is, in the letters of the dial, and on the right whether a car is there. A tool has a way back in front. */
@Composable
internal fun PageHeader(state: ObdUiState, onBack: (() -> Unit)?, onConnection: () -> Unit, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().heightIn(min = 52.dp).padding(end = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    onBack?.let {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = it)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) { LfaGlyph(LfaIcon.BACK, Silver, size = 24.dp) }
    }
    Text(
        state.screen.title,
        Modifier.weight(1f).padding(start = if (onBack == null) 16.dp else 0.dp, end = 8.dp).semantics { heading() },
        color = Color.White, fontSize = 21.sp, lineHeight = 25.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold,
        // A title does not change, so its digits can stand as close as the letters.
        style = LocalTextStyle.current.copy(fontFeatureSettings = null),
    )
    if (state.screen != AppScreen.CONNECT) ConnectionChip(state, onConnection)
}

/** One word on the connection. It opens the page where a car is picked or let go. */
@Composable
private fun ConnectionChip(state: ObdUiState, onClick: () -> Unit) {
    val (text, tint) = when {
        state.connectedName?.startsWith("Demo") == true -> "Demo" to Amber
        state.replay -> "Replay" to Amber
        state.connectedName != null && state.carOff -> "Car is off" to Amber
        state.connectedName != null -> "Connected" to EvGreen
        state.waitingForCar -> "Connecting…" to Amber
        else -> "Connect" to Ice
    }
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.heightIn(min = 48.dp).padding(vertical = 5.dp).clip(shape).background(Color(0xFF0E1317)).border(1.dp, Color(0xFF343C44), shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LfaGlyph(LfaIcon.LINK, tint, size = 17.dp)
        Text(text, color = Silver, fontSize = 13.sp, maxLines = 1)
    }
}
