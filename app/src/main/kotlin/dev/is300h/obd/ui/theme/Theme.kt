package dev.is300h.obd.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.is300h.obd.R
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Silver

private val ClusterFont = FontFamily(Font(R.font.saira_display, FontWeight.Bold))

private val DialShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(10.dp),
)

/** One look for the whole app: the black dial. It does not follow the phone's light theme. */
@Composable
fun DialTheme(content: @Composable () -> Unit) {
    MaterialTheme(DialColors, shapes = DialShapes, typography = DialType) {
        CompositionLocalProvider(LocalClusterFont provides ClusterFont, LocalContentColor provides Silver, content = content)
    }
}
