package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** A card with a headline. One tap opens or closes the explanation under it. */
@Composable
internal fun Explained(
    startOpen: Boolean,
    headline: @Composable () -> Unit,
    explanation: @Composable () -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(startOpen) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Card)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 48.dp)
                .semantics { stateDescription = if (open) "Explanation shown" else "Explanation hidden" }
                .clickable { open = !open }.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) { headline() }
            Text(if (open) "−" else "+", color = Muted, fontSize = 20.sp, modifier = Modifier.padding(start = 10.dp))
        }
        if (open) {
            Column(
                Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) { explanation() }
        }
    }
}

/** A line that opens a check outside the menu. */
@Composable
internal fun MenuLink(text: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier) = Box(
    modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onClick?.invoke() },
    contentAlignment = Alignment.CenterStart,
) { Text(text, color = Ice, fontSize = 15.sp) }

/** A small heading with a sentence under it. */
@Composable
internal fun Explanation(heading: String, text: String) {
    Column {
        Text(heading, color = Muted, fontSize = 12.sp)
        Text(text, color = Silver, fontSize = 14.sp, lineHeight = 19.sp)
    }
}
