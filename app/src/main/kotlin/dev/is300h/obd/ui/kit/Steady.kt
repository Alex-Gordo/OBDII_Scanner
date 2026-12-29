package dev.is300h.obd.ui.kit

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.TextUnit

/** A sentence that changes while driving. It always takes the lines that the longest of [all] needs, so nothing under it moves. */
@Composable
internal fun SteadyText(text: String, all: List<String>, style: TextStyle) = BoxWithConstraints {
    val full = LocalTextStyle.current.merge(style)
    val measurer = rememberTextMeasurer(cacheSize = 0)
    val density = LocalDensity.current
    val lines = remember(constraints.maxWidth, all, full, density) {
        all.maxOf { measurer.measure(it, full, constraints = constraints.copy(minWidth = 0, minHeight = 0)).lineCount }
    }
    Text(text, style = full, minLines = lines)
}

/**
 * A text whose length changes with a value, or that goes away without one.
 * The most lines that it ever took under this [name] stay free, so the rows below do not move.
 */
@Composable
internal fun KeptLines(
    name: String, text: String?, modifier: Modifier = Modifier, color: Color = Color.Unspecified, fontSize: TextUnit, lineHeight: TextUnit = TextUnit.Unspecified,
) {
    var lines by remember(name) { mutableIntStateOf(0) }
    if (text == null && lines == 0) return
    Text(
        text.orEmpty(), modifier, color = color, fontSize = fontSize, lineHeight = lineHeight, minLines = lines.coerceAtLeast(1),
        onTextLayout = { if (it.lineCount > lines) lines = it.lineCount },
    )
}
