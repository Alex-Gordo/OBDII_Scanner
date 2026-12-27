package dev.is300h.obd.lfa

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** Says why the numbers are not the car's, and fixes it with one tap. */
@Composable
internal fun ConnectButton(state: String, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier.heightIn(min = 48.dp).clip(shape).background(Color(0xFF0B141B)).border(1.dp, Ice.copy(alpha = 0.45f), shape)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        LfaGlyph(LfaIcon.LINK, Ice, size = 20.dp)
        Column {
            Text("Connect", color = Ice, fontSize = 14.sp, maxLines = 1)
            Text(state, color = Muted, fontSize = 11.sp, maxLines = 1)
        }
    }
}
