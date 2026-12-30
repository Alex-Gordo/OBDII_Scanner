package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Engine and inverter at the foot of the screen, with the clock while nothing else shows it. */
@Composable
internal fun BottomStrip(reading: ClusterReading, showClock: Boolean, modifier: Modifier) {
    Box(modifier.fillMaxWidth().height(StripHeight).padding(horizontal = 20.dp)) {
        StripValue("ENGINE", if (!reading.rpmKnown) "—" else if (reading.ev) "Off" else "On", Modifier.align(Alignment.CenterStart))
        if (showClock) StripValue("", reading.clock, Modifier.align(Alignment.Center))
        // The app only reads it while a hybrid page is open. After that a lost answer leaves a dash.
        if (rememberLast(reading.connected to reading.demo, reading.inverterC) != null) {
            Row(Modifier.align(Alignment.CenterEnd)) {
                StripValue("INV", "")
                SteadyNumber("188°C") { widest -> StripValue("", widest ?: reading.inverterC?.let { "${it.roundToInt()}°C" } ?: "—") }
            }
        }
    }
}

@Composable
private fun StripValue(label: String, value: String, modifier: Modifier = Modifier) {
    Text(
        buildAnnotatedString {
            if (label.isNotEmpty()) withStyle(SpanStyle(color = Muted)) { append("$label ") }
            append(value)
        },
        color = Silver,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        modifier = modifier,
    )
}
