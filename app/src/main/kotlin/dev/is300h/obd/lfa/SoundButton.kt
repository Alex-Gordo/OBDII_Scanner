package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Switches the engine sound with a tap. A long press opens its settings. */
@Composable
internal fun SoundButton(status: SoundStatus, modifier: Modifier, actions: ClusterActions) {
    val shape = RoundedCornerShape(10.dp)
    val tap = when (status) {
        SoundStatus.OFF -> "Turn on"
        SoundStatus.PAUSED -> "Play again"
        else -> "Turn off"
    }
    Row(
        modifier.heightIn(min = 48.dp).clip(shape).background(Color(0xFF0B141B)).border(1.dp, status.tint.copy(alpha = 0.45f), shape)
            .combinedClickable(
                onClickLabel = tap,
                onLongClickLabel = "Engine sound settings",
                onLongClick = { actions.onMenu?.invoke(ClusterMenu.SETTINGS) },
                onClick = { actions.onSound?.invoke(status == SoundStatus.OFF || status == SoundStatus.PAUSED) },
            ).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        LfaGlyph(if (status == SoundStatus.ON) LfaIcon.SOUND else LfaIcon.SOUND_OFF, status.tint, size = 20.dp)
        Column {
            Text("Sound", color = Silver, fontSize = 14.sp, maxLines = 1)
            Box {
                // Room for the longest status, so the button keeps its size.
                SoundStatus.entries.forEach { StatusText(it, Modifier.alpha(0f).clearAndSetSemantics {}) }
                StatusText(status)
            }
        }
    }
}

@Composable
private fun StatusText(status: SoundStatus, modifier: Modifier = Modifier) = Text(status.label, modifier, color = status.tint, fontSize = 11.sp, maxLines = 1)
