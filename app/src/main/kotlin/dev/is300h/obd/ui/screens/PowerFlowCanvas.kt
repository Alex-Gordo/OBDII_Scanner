package dev.is300h.obd.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.Hint
import dev.is300h.obd.lfa.Ice
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Muted
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.drawGlyph
import dev.is300h.obd.pid.PowerFlowState
import dev.is300h.obd.ui.kit.PanelCard
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.max

private class Node(val name: String, val icon: LfaIcon, val x: Float, val y: Float)

private val Engine = Node("Engine", LfaIcon.ENGINE, 0.15f, 0.24f)
private val Mg1 = Node("MG1", LfaIcon.BOLT, 0.50f, 0.24f)
private val Battery = Node("Battery", LfaIcon.HV_BATTERY, 0.85f, 0.50f)
private val Mg2 = Node("MG2", LfaIcon.BOLT, 0.50f, 0.76f)
private val Wheels = Node("Wheels", LfaIcon.CAR, 0.15f, 0.76f)

/** Where the power goes right now. */
@Composable
internal fun PowerFlowCard(flow: PowerFlowState) = PanelCard {
    val measurer = rememberTextMeasurer()
    Text(flow.summary, color = Silver, fontSize = 15.sp)
    Canvas(Modifier.fillMaxWidth().height(190.dp)) {
        path(Engine, Mg1, flow.engineToMg1, false, if (flow.mg1ToBattery) EvGreen else Ice)
        path(Mg1, Battery, flow.mg1ToBattery, false, EvGreen)
        path(Battery, Mg2, flow.batteryToMg2, flow.mg2ToBattery)
        path(Mg2, Wheels, flow.mg2ToWheels, flow.wheelsToMg2)
        path(Engine, Wheels, flow.engineToWheels, false)
        listOf(Engine, Mg1, Battery, Mg2, Wheels).forEach { node(it, measurer) }
    }
    Hint("MG1 and MG2 are the two electric motors. A lit path is in use: blue drives the car, green charges the battery.")
    Text("Battery ${num(flow.batteryKw, 1)} kW · MG2 ${num(flow.mg2Kw, 1)} kW", color = Muted, fontSize = 13.sp)
}

private fun DrawScope.at(node: Node) = Offset(size.width * node.x, size.height * node.y)

/** A line that glows while power runs [forth] or [back], with an arrow in that direction. */
private fun DrawScope.path(from: Node, to: Node, forth: Boolean, back: Boolean, tint: Color = Ice) {
    val start = if (back) at(to) else at(from)
    val end = if (back) at(from) else at(to)
    if (!forth && !back) {
        drawLine(Color(0xFF39424B), start, end, 2.dp.toPx(), StrokeCap.Round)
        return
    }
    val color = if (back) EvGreen else tint
    listOf(16f to 0.10f, 9f to 0.22f, 3.5f to 1f).forEach { (width, alpha) ->
        drawLine(color.copy(alpha = alpha), start, end, width.dp.toPx(), StrokeCap.Round)
    }
    val middle = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f)
    val angle = atan2(end.y - start.y, end.x - start.x) * 180f / PI.toFloat()
    val tip = 8.dp.toPx()
    rotate(angle, middle) {
        val arrow = Path().apply {
            moveTo(middle.x + tip, middle.y)
            lineTo(middle.x - tip * 0.7f, middle.y - tip)
            lineTo(middle.x - tip * 0.7f, middle.y + tip)
            close()
        }
        drawPath(arrow, Color.White)
    }
}

private fun DrawScope.node(node: Node, measurer: TextMeasurer) {
    val center = at(node)
    val text = measurer.measure(node.name, TextStyle(color = Silver, fontSize = 13.sp))
    val icon = 22.dp.toPx()
    // Large text needs a larger tile, or the name would run over its edge.
    val box = Size(max(66.dp.toPx(), text.size.width + 16.dp.toPx()), icon + text.size.height + 14.dp.toPx())
    val corner = center - Offset(box.width / 2f, box.height / 2f)
    val round = CornerRadius(8.dp.toPx())
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2B3138), Color(0xFF12171C)), corner.y, corner.y + box.height), corner, box, round)
    drawRoundRect(Color(0xFF5A646E), corner, box, round, Stroke(1.dp.toPx()))
    drawGlyph(node.icon, Offset(center.x, corner.y + 6.dp.toPx() + icon / 2f), icon, Silver)
    drawText(text, topLeft = Offset(center.x - text.size.width / 2f, corner.y + icon + 8.dp.toPx()))
}
