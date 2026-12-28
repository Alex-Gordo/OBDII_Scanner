package dev.is300h.obd.ui.energy

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import dev.is300h.obd.lfa.EvGreen
import dev.is300h.obd.lfa.LfaIcon
import dev.is300h.obd.lfa.Silver
import dev.is300h.obd.lfa.drawGlyph
import dev.is300h.obd.pid.PowerFlowState

private const val HEIGHT = 0.375f
private const val NODE = 4.5f

/** The car with the power on its way: engine, both motors, battery and wheels. */
@Composable
internal fun EnergyScene(flow: PowerFlowState, speedKmh: Int, soc: Double?, rearDrive: Boolean, modifier: Modifier = Modifier) {
    val links = energyLinks(flow, rearDrive)
    val strengths = links.map { animateFloatAsState(if (it.on) 1f else 0f, tween(if (it.on) 450 else 120), label = "power") }
    val motion = rememberEnergyMotion(speedKmh, flow.batteryKw ?: 0.0, links.any { it.on })
    val measurer = rememberTextMeasurer()
    val names = listOf("MG1", "MG2").map { measurer.measure(it, TextStyle(Silver, 11.sp, FontWeight.SemiBold)) }
    fun tint(vararg index: Int) = index.firstOrNull { links[it].on }?.let { links[it].color }
    Canvas(modifier.aspectRatio(1f / HEIGHT).clearAndSetSemantics { }) {
        val unit = size.width / 100f
        scale(unit, unit, Offset.Zero) {
            drawRoad(motion.road)
            drawCar()
            val driven = if (links[0].on && links[5].on) Silver else tint(0, 5, 6)
            drawWheel(RearWheel, motion.wheelDegrees, driven.takeIf { rearDrive })
            drawWheel(FrontWheel, motion.wheelDegrees, driven.takeIf { !rearDrive })
            links.forEach { drawTrack(it) }
            links.forEachIndexed { i, link -> drawPower(link, strengths[i].value, motion.flow) }
            node(EngineAt, tint(0, 1))
            node(Mg1At, tint(2, 7, 1))
            node(Mg2At, tint(3, 4, 5, 6))
            node(BatteryAt, tint(2, 4, 3))
            soc?.let { drawCharge(it.toFloat() / 100f) }
        }
        drawGlyph(LfaIcon.ENGINE, EngineAt * unit, NODE * 1.35f * unit, Silver)
        names.zip(listOf(Mg1At, Mg2At)).forEach { (text, at) ->
            drawText(text, topLeft = at * unit - Offset(text.size.width / 2f, text.size.height / 2f))
        }
    }
}

private fun DrawScope.node(at: Offset, tint: Color?) {
    tint?.let { drawCircle(Brush.radialGradient(listOf(it.copy(alpha = 0.55f), Color.Transparent), at, NODE * 1.8f), NODE * 1.8f, at) }
    drawCircle(Brush.verticalGradient(listOf(Color(0xFF333B43), Color(0xFF0E1216)), at.y - NODE, at.y + NODE), NODE, at)
    drawCircle(tint ?: Color(0xFF66727C), NODE, at, style = Stroke(if (tint == null) 0.3f else 0.5f))
}

/** A small battery that is as full as the real one. */
private fun DrawScope.drawCharge(level: Float) {
    val corner = BatteryAt - Offset(3f, 1.7f)
    drawRoundRect(Silver, corner, Size(5.6f, 3.4f), CornerRadius(0.5f), Stroke(0.35f))
    drawRect(Silver, BatteryAt + Offset(2.8f, -0.7f), Size(0.5f, 1.4f))
    drawRect(EvGreen, corner + Offset(0.5f, 0.5f), Size(4.6f * level.coerceIn(0f, 1f), 2.4f))
}
