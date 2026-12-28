package dev.is300h.obd.lfa

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp

/** Each alert with its reading, what it means, and what to do. The newest one starts open. */
@Composable
internal fun AlertList(active: List<ClusterAlert>) {
    if (active.isEmpty()) {
        Text("No active alerts", color = Silver, fontSize = 15.sp)
        Hint(
            "The app watches for new trouble codes, a hot engine, inverter, or hybrid battery, a weak 12 V battery, and uneven battery blocks.",
        )
    }
    active.forEachIndexed { index, alert ->
        key(alert.title) {
            Explained(
                startOpen = index == 0,
                headline = {
                    val tint = if (alert.severity == "HIGH") Hot else Amber
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(tint, 12.sp, FontWeight.SemiBold)) { append(alert.severity) }
                            append("  ${alert.title}")
                        },
                        color = Silver, fontSize = 15.sp,
                    )
                    Text(alert.detail, color = Muted, fontSize = 13.sp)
                },
            ) {
                if (alert.meaning.isNotEmpty()) Explanation("What it means", alert.meaning)
                if (alert.action.isNotEmpty()) Explanation("What to do", alert.action)
                if (alert.seen.isNotEmpty()) Text(alert.seen, color = Muted, fontSize = 12.sp)
            }
        }
    }
}
