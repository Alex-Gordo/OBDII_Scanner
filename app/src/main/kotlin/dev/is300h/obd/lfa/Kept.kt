package dev.is300h.obd.lfa

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.TextUnit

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

/** A number that ends at the same place and takes the room of the [widest] one, so what stands before it does not move. */
@Composable
internal fun SteadyNumber(widest: String, modifier: Modifier = Modifier, number: @Composable (String?) -> Unit) = Box(modifier, Alignment.CenterEnd) {
    Box(Modifier.alpha(0f).clearAndSetSemantics {}) { number(widest) }
    number(null)
}

/** Keeps the most width that a value ever took under this [name], for values without a known longest one. */
@Composable
internal fun KeptWidth(name: String, value: @Composable () -> Unit) {
    val most = remember(name) { intArrayOf(0) }
    Box(Modifier.layout { box, constraints ->
        val placed = box.measure(constraints)
        most[0] = maxOf(most[0], placed.width).coerceAtMost(constraints.maxWidth)
        layout(most[0], placed.height) { placed.place(most[0] - placed.width, 0) }
    }) { value() }
}
