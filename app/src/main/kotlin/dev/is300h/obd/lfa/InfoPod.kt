package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp

private val Rule = Color(0xFF353C44)

/** Portrait: the raised panel at the foot of the dashboard, with the clock beside the driving info. */
@Composable
internal fun InfoPod(reading: ClusterReading, page: InfoPage, actions: ClusterActions, modifier: Modifier) = BoxWithConstraints(modifier) {
    // Drawn for a 452 dp wide phone. A narrower one shrinks it as a whole, like the dial.
    val scale = (maxWidth / 452.dp).coerceIn(0.6f, 1.15f)
    Canvas(Modifier.fillMaxSize()) {
        val edge = podEdge(size.width, size.height)
        val fill = Path().apply {
            addPath(edge)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(Color(0xFF151A21), Color(0xFF080B0F))))
        drawPath(edge, Brush.verticalGradient(listOf(Color(0xFF79828B), Color(0xFF2B3138))), style = Stroke(1.5.dp.toPx()))
    }
    Row(
        Modifier.align(Alignment.Center).width(maxWidth * 0.80f).height(maxHeight).infoButton(reading, page, actions),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp * scale),
    ) {
        Column(Modifier.width(126.dp * scale), Arrangement.spacedBy(5.dp * scale), Alignment.CenterHorizontally) {
            Numeral(reading.clock, 38f * scale)
            Label(reading.date, 14f * scale)
        }
        Box(Modifier.width(1.dp).height(84.dp * scale).background(Rule))
        InfoFigures(reading, page, scale, Modifier.weight(1f))
    }
}

/** Landscape: a smaller clock over the driving info, on the right of the dial. Kept calm, so the dial leads. */
@Composable
internal fun InfoColumn(reading: ClusterReading, page: InfoPage, actions: ClusterActions, modifier: Modifier) = BoxWithConstraints(modifier) {
    val scale = (maxWidth / 250.dp).coerceIn(0.6f, 1.1f)
    Column(
        Modifier.infoButton(reading, page, actions).padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp * scale),
    ) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Numeral(reading.clock, 46f * scale)
            // The clock comes first where there is no room for both.
            if (this@BoxWithConstraints.maxWidth >= 152.dp) Label(reading.date, 13f * scale)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Rule))
        InfoFigures(reading, page, scale)
    }
}

/** The whole panel is one button. A screen reader hears it as one sentence. */
private fun Modifier.infoButton(reading: ClusterReading, page: InfoPage, actions: ClusterActions): Modifier {
    val go = { actions.onInfo?.invoke(page.next) }
    val spoken = spokenInfo(page, reading)
    return clickable(null, indication = null) { go() }.clearAndSetSemantics {
        contentDescription = spoken
        role = Role.Button
        onClick("Show ${page.next.title.substringBefore(',').lowercase()}") { go(); true }
    }
}

/** Raised middle, sloping shoulders, flat feet. */
private fun podEdge(w: Float, h: Float): Path {
    val lip = h * 0.72f
    return Path().apply {
        moveTo(0f, lip)
        quadraticTo(w * 0.030f, lip, w * 0.050f, lip * 0.80f)
        lineTo(w * 0.095f, h * 0.12f)
        quadraticTo(w * 0.110f, 0f, w * 0.150f, 0f)
        lineTo(w * 0.850f, 0f)
        quadraticTo(w * 0.890f, 0f, w * 0.905f, h * 0.12f)
        lineTo(w * 0.950f, lip * 0.80f)
        quadraticTo(w * 0.970f, lip, w, lip)
    }
}
