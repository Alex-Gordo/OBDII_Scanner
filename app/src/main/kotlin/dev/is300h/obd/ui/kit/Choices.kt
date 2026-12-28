package dev.is300h.obd.ui.kit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Silver

/** One choice out of a few, white when chosen, as on the dial's Normal and Sport switch. */
@Composable
internal fun <T> Choices(options: List<Pair<T, String>>, chosen: T, onChoose: (T) -> Unit) = FlowRow(
    Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    options.forEach { (value, label) ->
        val on = value == chosen
        Box(
            Modifier.weight(1f).heightIn(min = 48.dp).clip(RoundedCornerShape(6.dp))
                .background(if (on) Color.White else Color(0xFF252B32))
                .selectable(on, role = Role.RadioButton) { onChoose(value) }.padding(horizontal = 12.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(label, color = if (on) Color(0xFF0B0E12) else Silver, fontSize = 15.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center)
        }
    }
}
