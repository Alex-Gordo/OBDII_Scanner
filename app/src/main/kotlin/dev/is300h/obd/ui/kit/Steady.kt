package dev.is300h.obd.ui.kit

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer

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
