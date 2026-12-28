package dev.is300h.obd.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Amber
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.LfaGlyph
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.ui.ObdUiState
import dev.is300h.obd.ui.ObdViewModel

/** The way back to the dial on the left, the car on the right. */
@Composable
internal fun ClassicHeader(state: ObdUiState, viewModel: ObdViewModel, onDial: () -> Unit, modifier: Modifier, wordmark: Boolean = true) = Row(
    modifier.heightIn(min = 60.dp).padding(horizontal = 12.dp, vertical = 6.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
) {
    if (state.lfaCluster) HeaderButton(LfaIcon.GAUGE, "Dial", null, Silver, onDial) else if (wordmark) Wordmark()
    Spacer(Modifier.width(10.dp))
    val waiting = state.connecting || (state.linkLost && (state.autoStart || state.checks.carTest.running))
    if (state.connectedName != null) {
        HeaderButton(LfaIcon.LINK, "Disconnect", state.connectedName, EvGreen, viewModel::disconnect)
    } else if (waiting) {
        HeaderButton(LfaIcon.LINK, "Cancel", "Connecting…", Amber, viewModel::disconnect)
    }
}

@Composable
private fun Wordmark() = Text(
    "OBDII Scanner",
    Modifier.padding(start = 4.dp),
    color = Muted, fontSize = 17.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold,
)

@Composable
private fun HeaderButton(icon: LfaIcon, text: String, note: String?, tint: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.heightIn(min = 48.dp).clip(shape).background(Color(0xFF12171C)).border(1.dp, Color(0xFF343C44), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LfaGlyph(icon, tint, size = 20.dp)
        Column {
            Text(text, color = Silver, fontSize = 15.sp, lineHeight = 18.sp, maxLines = 1)
            note?.let { Text(it, color = Muted, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 130.dp)) }
        }
    }
}

/** What this page is, in the letters of the dial, and what the app is doing. A tool has a way back in front. */
@Composable
internal fun PageTitle(title: String, status: String, onBack: (() -> Unit)?, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth().heightIn(min = 48.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    onBack?.let {
        Box(
            Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClick = it)
                .semantics { contentDescription = "Back" },
            contentAlignment = Alignment.Center,
        ) { LfaGlyph(LfaIcon.BACK, Silver, size = 24.dp) }
    }
    Column(Modifier.padding(start = if (onBack == null) 16.dp else 0.dp, end = 16.dp)) {
        Text(
            title,
            Modifier.semantics { heading() },
            color = Color.White, fontSize = 21.sp, lineHeight = 26.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold,
        )
        Text(status, color = Muted, fontSize = 12.sp, lineHeight = 16.sp)
    }
}
