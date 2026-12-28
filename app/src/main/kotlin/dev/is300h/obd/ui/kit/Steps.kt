package dev.is300h.obd.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LocalClusterFont

/** What to do, in order. */
@Composable
internal fun Steps(steps: List<String>) = PanelCard {
    steps.forEachIndexed { index, step ->
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("${index + 1}", color = Ice, fontSize = 18.sp, lineHeight = 22.sp, fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold)
            Text(step, Modifier.weight(1f))
        }
    }
}
