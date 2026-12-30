package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** What needs the driver now, in a few words. Tap for the explanation. */
data class UrgentNotice(val title: String, val advice: String)

private val AlarmRed = Color(0xFFB3170C)

/**
 * Stays on the dashboard for as long as the reading is dangerous. A screen reader says it at once.
 * With little height it is [slim], and a wide window puts both texts on [oneLine].
 */
@Composable
internal fun UrgentBanner(notice: UrgentNotice, slim: Boolean, oneLine: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.heightIn(min = 48.dp).semantics { liveRegion = LiveRegionMode.Assertive }
            .background(AlarmRed)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LfaGlyph(LfaIcon.ALERT, Color.White, size = if (slim) 24.dp else 34.dp)
        if (oneLine) {
            Text(notice.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(notice.advice, color = Color.White, fontSize = 13.sp)
        } else {
            Column {
                Text(notice.title, color = Color.White, fontSize = if (slim) 16.sp else 20.sp, fontWeight = FontWeight.Bold)
                Text(notice.advice, color = Color.White, fontSize = if (slim) 13.sp else 15.sp)
            }
        }
    }
}
