package dev.is300h.obd.ui.kit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.LocalClusterFont
import dev.is300h.obd.lfa.Muted

internal class HeroValue(val value: String, val unit: String, val label: String, val tint: Color = Color.White)

/** The font has much room above and below its numerals. Without this the unit floats far under its number. */
private val Tight = TextStyle(platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both))

/** The two or three numbers that a page is about, in the numerals of the dial. */
@Composable
internal fun HeroRow(vararg values: HeroValue) = FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly) {
    values.forEach {
        Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(it.label.uppercase(), color = Muted, fontSize = 11.sp, letterSpacing = 1.sp)
            HeroNumber(it.value, it.tint)
            Text(it.unit, color = Muted, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun HeroNumber(text: String, tint: Color = Color.White) = Text(
    text,
    Modifier.padding(top = 4.dp, bottom = 2.dp).height(with(LocalDensity.current) { 32.sp.toDp() }).wrapContentHeight(unbounded = true),
    color = tint, fontSize = 40.sp, lineHeight = 34.sp, style = Tight,
    fontFamily = LocalClusterFont.current, fontWeight = FontWeight.Bold, maxLines = 1,
)
