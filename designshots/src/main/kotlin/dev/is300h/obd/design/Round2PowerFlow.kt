package dev.is300h.obd.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PowerFlowDiagram(look: Round2Look, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(230.dp).background(look.surface, RoundedCornerShape(look.radius))) {
        Canvas(Modifier.fillMaxSize().padding(8.dp)) {
            val nodes = listOf(
                Offset(size.width * 0.16f, size.height * 0.30f),
                Offset(size.width * 0.50f, size.height * 0.30f),
                Offset(size.width * 0.84f, size.height * 0.30f),
                Offset(size.width * 0.16f, size.height * 0.72f),
                Offset(size.width * 0.50f, size.height * 0.72f),
            )
            fun arrow(from: Int, to: Int, on: Boolean) {
                drawLine(if (on) look.accent else look.muted, nodes[from], nodes[to], strokeWidth = if (on) 6f else 2f)
            }
            arrow(0, 1, true)
            arrow(1, 2, false)
            arrow(2, 4, true)
            arrow(4, 3, true)
            nodes.forEach { at ->
                drawCircle(look.surface, radius = 30f, center = at)
                drawCircle(look.secondary, radius = 30f, center = at, style = Stroke(width = 3f))
            }
        }
        FlowLabel(look, "ENGINE", "8.1 kW", Alignment.TopStart, 0.02f)
        FlowLabel(look, "MG1", "idle", Alignment.TopCenter, 0f)
        FlowLabel(look, "BATTERY", "6.4 kW", Alignment.TopEnd, 0.02f)
        FlowLabel(look, "WHEELS", "62 km/h", Alignment.BottomStart, 0.02f)
        FlowLabel(look, "MG2", "11.2 kW", Alignment.BottomCenter, 0f)
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.FlowLabel(
    look: Round2Look,
    name: String,
    value: String,
    alignment: Alignment,
    pad: Float,
) {
    Column(Modifier.align(alignment).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(name, color = look.text, fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = look.font)
        Text(value, color = look.accent, fontSize = 11.sp, fontFamily = look.font)
    }
}
