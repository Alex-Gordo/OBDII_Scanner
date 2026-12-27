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
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Icons on a 24 × 24 grid. [line] is stroked, [solid] is filled. */
enum class LfaIcon(line: String = "", solid: String = "") {
    GAUGE(
        line = "M5.5 19 A9 9 0 1 1 18.5 19 M12 13.5 L16 8.5 M5.8 12.5 H7 M12 6.3 V7.4 M17 12.5 H18.2",
        solid = "M10.4 13.5 a1.6 1.6 0 1 0 3.2 0 a1.6 1.6 0 1 0 -3.2 0 Z",
    ),
    HYBRID(
        line = "M6 6 H18 M6 18 H18 M6 7 V17 M18 7 V17",
        solid = "M3 4 H8 V8 H3 Z M16 4 H21 V8 H16 Z M3 16 H8 V20 H3 Z M16 16 H21 V20 H16 Z M13 8.5 L9.5 12.6 H11.8 L11 15.5 L14.5 11.4 H12.2 Z",
    ),
    HV_BATTERY(
        line = "M3 7.5 H19.5 V16.5 H3 Z M21.5 10.5 V13.5",
        solid = "M5 9.5 H15 V14.5 H5 Z",
    ),
    CAR_BATTERY(line = "M3 8 H21 V19 H3 Z M6 8 V5.5 H9 V8 M15 8 V5.5 H18 V8 M6 13 H9.5 M14.5 13 H18 M16.25 11.25 V14.75"),
    COOLANT(
        line = "M12 3.5 V13 M12 5 H15 M12 8 H15 M3 17.5 Q5.2 15.5 7.5 17.5 T12 17.5 T16.5 17.5 T21 17.5 M3 21 Q5.2 19 7.5 21 T12 21 T16.5 21 T21 21",
        solid = "M9.8 13 a2.2 2.2 0 1 0 4.4 0 a2.2 2.2 0 1 0 -4.4 0 Z",
    ),
    FUEL(line = "M5 20 V4.5 H13.5 V20 M3.5 20 H15 M7 7 H11.5 V10.5 H7 Z M13.5 12 H16 V17 Q17.7 19 19.3 17 V8.5 L16.5 5.5"),
    ENGINE(line = "M7 9 H9.5 V7 H15 V9 H17 L19 11.5 V18 H9.5 L7 15.5 Z M9.5 4.5 H15 M12.2 4.5 V7 M4 9.5 V15.5 M4 12.5 H7 M21.5 11.5 V17.5 M19 14.5 H21.5"),
    BOLT(solid = "M13.5 2.5 L5.5 13.5 H11 L9.5 21.5 L18.5 9.8 H12.6 Z"),
    ALERT(solid = "M12 3 L22 20.5 H2 Z M11.1 9 L11.4 15 H12.6 L12.9 9 Z M11 16.6 H13 V18.5 H11 Z"),
    MUSIC(
        line = "M9.5 17.5 V5.5 L19 3.8 V15.5 M9.5 9 L19 7.3",
        solid = "M3.9 17.8 a2.9 2.5 0 1 0 5.8 0 a2.9 2.5 0 1 0 -5.8 0 Z M13.4 15.8 a2.9 2.5 0 1 0 5.8 0 a2.9 2.5 0 1 0 -5.8 0 Z",
    ),
    TRIP(
        line = "M6 9 V15 Q6 19 9.2 19 Q12.3 19 12.3 15 V9 Q12.3 5 15.2 5 Q18 5 18 9 V15",
        solid = "M3.7 7 a2.3 2.3 0 1 0 4.6 0 a2.3 2.3 0 1 0 -4.6 0 Z M15.7 17 a2.3 2.3 0 1 0 4.6 0 a2.3 2.3 0 1 0 -4.6 0 Z",
    ),
    SETTINGS(
        line = "M12 5.2 A6.8 6.8 0 1 1 11.99 5.2 Z M12 9.4 A2.6 2.6 0 1 1 11.99 9.4 Z M12 2.5 V5 M12 19 V21.5 M2.5 12 H5 M19 12 H21.5 M5.3 5.3 L7.1 7.1 M16.9 16.9 L18.7 18.7 M5.3 18.7 L7.1 16.9 M16.9 7.1 L18.7 5.3",
    ),
    LINK(line = "M8 7.5 L16 16.5 L12 20.5 V3.5 L16 7.5 L8 16.5"),
    MENU(line = "M4 7 H20 M4 12 H20 M4 17 H20"),
    ;

    internal val linePath = line.takeIf { it.isNotEmpty() }?.let { PathParser().parsePathString(it).toPath() }
    internal val solidPath = solid.takeIf { it.isNotEmpty() }?.let {
        PathParser().parsePathString(it).toPath().apply { fillType = androidx.compose.ui.graphics.PathFillType.EvenOdd }
    }
}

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
