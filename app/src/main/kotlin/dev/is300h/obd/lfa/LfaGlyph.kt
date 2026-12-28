package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val IconStroke = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)

internal fun DrawScope.drawGlyph(icon: LfaIcon, center: Offset, side: Float, tint: Color) {
    translate(center.x - side / 2f, center.y - side / 2f) {
        scale(side / 24f, side / 24f, pivot = Offset.Zero) {
            icon.linePath?.let { drawPath(it, tint, style = IconStroke) }
            icon.solidPath?.let { drawPath(it, tint, style = Fill) }
        }
    }
}

@Composable
fun LfaGlyph(icon: LfaIcon, tint: Color, modifier: Modifier = Modifier, size: Dp = 18.dp) {
    Canvas(modifier.size(size)) { drawGlyph(icon, center, this.size.minDimension, tint) }
}

fun menuIcon(menu: ClusterMenu): LfaIcon = when (menu) {
    ClusterMenu.DASHBOARD -> LfaIcon.GAUGE
    ClusterMenu.HYBRID -> LfaIcon.HYBRID
    ClusterMenu.BATTERY -> LfaIcon.HV_BATTERY
    ClusterMenu.AUDIO -> LfaIcon.MUSIC
    ClusterMenu.ALERTS -> LfaIcon.ALERT
    ClusterMenu.TRIP -> LfaIcon.TRIP
    ClusterMenu.SETTINGS -> LfaIcon.SETTINGS
}
