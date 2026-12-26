package dev.is300h.obd.lfa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.cluster.LfaMath
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val Ink = Color(0xFF000000)
private val Face = Color(0xFF05070A)
private val Silver = Color(0xFFF4F7FA)
private val Muted = Color(0xFF9AA3AD)
private val Glow = Color(0xFFEAF8FF)
private val Cyan = Color(0xFFB7E7FF)
private val RedZone = Color(0xFFFF3A10)
private val Amber = Color(0xFFFF8A2A)
private val MenuHi = Color(0xFFE7EDF2)
private val Housing = Color(0xFF151C24)
private val Track = Color(0xFF3A4652)

private const val HUB_DROP = 0.52f
private const val GAUGE_RADIUS = 1.145f
/** Needle is omitted inside this fraction of the dial face so it never crosses the readouts. */
private const val NEEDLE_CLEAR = 0.58f
private const val BAND_INNER = 0.835f

@Composable
fun LfaCluster(
    reading: ClusterReading,
    pose: ClusterPose,
    modifier: Modifier = Modifier,
    onMenu: ((ClusterMenu) -> Unit)? = null,
    onClassic: (() -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Ink)) {
        val landscape = maxWidth > maxHeight
        val shownSlide = pose.slide.coerceIn(0f, 1.35f)
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val base = if (landscape) min(h * 0.58f, w * 0.32f) else min(w * 0.62f, h * 0.34f)
        val shrunk = if (landscape) base * 0.90f else min(w * 0.48f, h * 0.28f)
        fun diameterAt(s: Float) = lerp(base, shrunk, s.coerceIn(0f, 1.15f))
        val diameter = diameterAt(shownSlide)
        fun extent(d: Float) = d * 0.78f
        val margin = w * 0.012f
        val startX = w * 0.50f
        val peakD = diameterAt(LfaMath.SLIDE_OVERSHOOT)
        val maxPeak = w - margin - extent(peakD)
        val restX = startX + (maxPeak - startX) / LfaMath.SLIDE_OVERSHOOT
        val portraitMenuX = w * 0.64f
        val centerX = if (!landscape && shownSlide > 0.02f) {
            lerp(startX, portraitMenuX, shownSlide.coerceIn(0f, 1.15f) / 1.15f)
        } else {
            lerp(startX, restX, shownSlide)
        }
        val centerY = if (landscape) h * 0.48f else lerp(h * 0.34f, h * 0.70f, shownSlide.coerceIn(0f, 1f))
        val sideReveal = LfaMath.sideGaugeReveal(pose.startup)
        val leftWing = sideReveal * if (landscape) (1f - shownSlide.coerceIn(0f, 1f) * 0.05f) else (1f - shownSlide.coerceIn(0f, 1f))
        val rightWing = sideReveal * (1f - shownSlide.coerceIn(0f, 1f))

        if (shownSlide > 0.04f) {
            MenuPanel(
                reading = reading,
                menu = pose.menu,
                landscape = landscape,
                onMenu = onMenu,
                onClassic = onClassic,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(if (landscape) maxWidth * 0.40f else maxWidth * 0.58f)
                    .clipToBounds()
                    .graphicsLayer {
                        alpha = shownSlide.coerceIn(0f, 1f)
                        translationX = (1f - shownSlide.coerceIn(0f, 1f)) * -36f
                    },
            )
        }

        if (leftWing > 0.02f || rightWing > 0.02f) {
            SideGauges(
                reading = reading,
                centerX = centerX,
                centerY = centerY,
                diameter = diameter,
                leftAlpha = leftWing,
                rightAlpha = rightWing,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val blur = pose.blur.coerceIn(0f, 1f)
        if (blur > 0.04f) {
            TachAssembly(reading, pose, diameter, centerX - blur * 22f, centerY, alpha = 0.18f * blur)
        }
        TachAssembly(reading, pose, diameter, centerX, centerY, alpha = 1f)

        if (shownSlide < 0.15f && sideReveal > 0.2f) {
            BottomStrip(
                reading = reading,
                alpha = sideReveal,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (landscape) 16.dp else 22.dp),
            )
        }
    }
}

@Composable
private fun TachAssembly(
    reading: ClusterReading,
    pose: ClusterPose,
    ringPx: Float,
    centerX: Float,
    centerY: Float,
    alpha: Float,
) {
    val density = LocalDensity.current
    val boxPx = ringPx * 1.28f
    val boxDp = with(density) { boxPx.toDp() }
    val left = with(density) { (centerX - boxPx / 2f).toDp() }
    val top = with(density) { (centerY - boxPx / 2f).toDp() }
    val shownRpm = if (pose.startup < 1f) LfaMath.startupNeedleRpm(pose.startup, reading.rpm) else reading.rpm
    val ev = reading.ev && pose.startup >= 0.98f
    Box(
        Modifier.offset(left, top).size(boxDp).graphicsLayer { this.alpha = alpha },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawDial(shownRpm, reading, ev, pose.startup)
        }
        Numerals(boxPx, ringPx, pose.startup)
        CenterReadout(reading, ev, boxPx, ringPx, pose.startup, density)
    }
}

private fun DrawScope.drawDial(rpm: Float, reading: ClusterReading, ev: Boolean, startup: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val outer = size.minDimension / 2f / 1.28f
    val ringW = outer * 0.118f
    val inner = outer - ringW
    val join = LfaMath.ringJoin(startup)
    val settled = startup >= 0.995f
    val glowWarm = if (settled) 0f else (1f - ((startup - 0.66f) / 0.30f).coerceIn(0f, 1f))
    val rim = lerpColor(Cyan, Amber, glowWarm * 0.85f)
    val bandOuter = inner * 0.985f
    val bandInner = inner * BAND_INNER

    val faceReveal = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.35f else 0f)
    drawCircle(Color.Black, radius = outer + 2f, center = c)
    drawCircle(
        brush = Brush.radialGradient(
            0.0f to Color(0xFF10151C),
            0.62f to Face,
            1.0f to Color(0xFF010203),
            center = c,
            radius = inner,
        ),
        radius = inner,
        center = c,
        alpha = faceReveal,
    )

    drawStartupDots(c, outer, inner, startup, join)

    if (join > 0.02f) {
        drawCircle(
            brush = Brush.sweepGradient(
                0.00f to Color(0xFF1A1F26),
                0.12f to Color(0xFF8E969E),
                0.22f to Color(0xFF3A424A),
                0.40f to Color(0xFF15191E),
                0.58f to Color(0xFF6E767E),
                0.74f to Color(0xFF2A3138),
                0.88f to Color(0xFF9AA2AA),
                1.00f to Color(0xFF1A1F26),
                center = c,
            ),
            radius = outer - ringW / 2f,
            center = c,
            style = Stroke(ringW),
            alpha = join,
        )
        drawCircle(Color(0xFF0A0D11), radius = inner + ringW * 0.06f, center = c, style = Stroke(ringW * 0.14f), alpha = join)
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color(0xFF0E1318),
                0.74f to Face,
                1.0f to Color(0xFF020304),
                center = c,
                radius = bandInner,
            ),
            radius = bandInner,
            center = c,
            alpha = join,
        )
        drawCircle(
            brush = Brush.radialGradient(
                0.0f to Color.Transparent,
                0.72f to rim.copy(alpha = 0.08f * join),
                1.0f to Glow.copy(alpha = 0.55f * join),
                center = c,
                radius = bandOuter,
            ),
            radius = bandOuter,
            center = c,
        )
        drawCircle(Glow.copy(alpha = 0.92f * join), radius = (bandOuter + bandInner) / 2f, center = c, style = Stroke(bandOuter - bandInner))
        drawCircle(Color.White.copy(alpha = 0.98f * join), radius = bandOuter - inner * 0.012f, center = c, style = Stroke(inner * 0.010f))
        drawCircle(rim.copy(alpha = 0.55f * join), radius = bandInner + inner * 0.01f, center = c, style = Stroke(inner * 0.008f))

        for (i in 0..40) {
            val rpmTick = i * (LfaMath.RPM_MAX / 40f)
            val major = i % 5 == 0
            val rad = Math.toRadians(LfaMath.needleDegrees(rpmTick).toDouble())
            val innerR = if (major) bandInner + inner * 0.02f else bandInner + inner * 0.055f
            val outerR = bandOuter - inner * 0.012f
            drawLine(
                Color(0xFF102028).copy(alpha = 0.88f * join),
                Offset(c.x + cos(rad).toFloat() * innerR, c.y + sin(rad).toFloat() * innerR),
                Offset(c.x + cos(rad).toFloat() * outerR, c.y + sin(rad).toFloat() * outerR),
                strokeWidth = if (major) outer * 0.010f else outer * 0.005f,
            )
        }
        val redStart = LfaMath.needleDegrees(LfaMath.REDLINE)
        val redSweep = LfaMath.needleDegrees(LfaMath.RPM_MAX) - redStart
        val bandMid = (bandOuter + bandInner) / 2f
        drawArc(
            color = RedZone.copy(alpha = 0.92f * join),
            startAngle = redStart,
            sweepAngle = redSweep,
            useCenter = false,
            topLeft = Offset(c.x - bandMid, c.y - bandMid),
            size = Size(bandMid * 2f, bandMid * 2f),
            style = Stroke(width = (bandOuter - bandInner) * 0.92f, cap = StrokeCap.Butt),
        )
        drawArc(
            color = Amber.copy(alpha = 0.70f * join),
            startAngle = redStart,
            sweepAngle = redSweep * 0.16f,
            useCenter = false,
            topLeft = Offset(c.x - bandMid, c.y - bandMid),
            size = Size(bandMid * 2f, bandMid * 2f),
            style = Stroke(width = (bandOuter - bandInner) * 0.92f, cap = StrokeCap.Butt),
        )

        for (mark in 0..LfaMath.SCALE_MAX) {
            val rad = Math.toRadians(LfaMath.needleDegrees(mark * 1000f).toDouble())
            val dot = Offset(c.x + cos(rad).toFloat() * outer * 1.07f, c.y + sin(rad).toFloat() * outer * 1.07f)
            drawCircle(Color.White.copy(alpha = 0.92f * join), radius = outer * 0.012f, center = dot)
        }
    }

    val needleOn = startup > 0.04f
    val hub = Offset(c.x, c.y + inner * HUB_DROP)
    if (needleOn && (!ev || startup < 0.98f)) {
        val shown = if (startup < 0.58f) 0f else rpm
        val clear = inner * NEEDLE_CLEAR
        val hole = Path().apply {
            addOval(Rect(c.x - clear, c.y - clear, c.x + clear, c.y + clear))
        }
        clipPath(hole, ClipOp.Difference) {
            drawNeedle(c, hub, inner, shown)
        }
    }

    if (needleOn) {
        drawLine(
            Color.White,
            Offset(hub.x - inner * 0.20f, hub.y),
            Offset(hub.x + inner * 0.20f, hub.y),
            strokeWidth = inner * 0.030f,
            cap = StrokeCap.Round,
        )
        drawCircle(Color.White, radius = inner * 0.018f, center = hub)
    }

}

private fun DrawScope.drawStartupDots(c: Offset, outer: Float, inner: Float, startup: Float, join: Float) {
    if (join >= 0.98f) return
    val tickCount = LfaMath.TICK_COUNT
    for (i in 0 until tickCount) {
        val reveal = LfaMath.dotReveal(startup, i, tickCount)
        if (reveal <= 0f) continue
        val rpmTick = i * (LfaMath.RPM_MAX / (tickCount - 1))
        val rad = Math.toRadians(LfaMath.needleDegrees(rpmTick).toDouble())
        val major = i % 5 == 0
        val r = if (major) outer * 1.07f else inner * 0.885f
        val mid = Offset(c.x + cos(rad).toFloat() * r, c.y + sin(rad).toFloat() * r)
        val glowR = if (major) outer * 0.028f else outer * 0.016f
        drawCircle(Glow.copy(alpha = 0.30f * reveal * (1f - join)), radius = glowR * 2.2f, center = mid)
        drawCircle(Color.White.copy(alpha = 0.95f * reveal * (1f - join * 0.65f)), radius = glowR, center = mid)
    }
}

private fun DrawScope.drawNeedle(c: Offset, hub: Offset, inner: Float, rpm: Float) {
    val targetR = inner * 0.90f
    val rad = Math.toRadians(LfaMath.needleDegrees(rpm).toDouble())
    val target = Offset(c.x + cos(rad).toFloat() * targetR, c.y + sin(rad).toFloat() * targetR)
    val dx = target.x - hub.x
    val dy = target.y - hub.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val aim = (atan2(dy, dx) * 180f / Math.PI.toFloat())
    rotate(aim, hub) {
        val tip = dist * 0.98f
        val path = Path().apply {
            moveTo(hub.x + inner * 0.05f, hub.y - inner * 0.038f)
            lineTo(hub.x + tip, hub.y - inner * 0.007f)
            lineTo(hub.x + tip, hub.y + inner * 0.007f)
            lineTo(hub.x + inner * 0.05f, hub.y + inner * 0.038f)
            close()
        }
        drawPath(path, Color.White)
    }
}

@Composable
private fun PowerMeter(packKw: Float?, ringPx: Float, density: Density) {
    val width = with(density) { (ringPx * 0.28f).toDp() }
    val height = with(density) { (ringPx * 0.055f).toDp() }
    Canvas(Modifier.width(width).height(height)) {
        val stroke = size.height * 0.42f
        val y = size.height * 0.55f
        val left = size.width * 0.04f
        val right = size.width * 0.96f
        val span = right - left
        fun seg(t0: Float, t1: Float, color: Color) {
            drawLine(color, Offset(left + span * t0, y), Offset(left + span * t1, y), stroke, StrokeCap.Butt)
        }
        seg(0.00f, 0.32f, Color(0xFF3DDC97))
        seg(0.34f, 0.66f, Cyan)
        seg(0.68f, 1.00f, Amber)
        val t = ((LfaMath.powerFraction(packKw) + 1f) * 0.5f).coerceIn(0f, 1f)
        val x = left + span * t
        drawCircle(Color.White, radius = size.height * 0.28f, center = Offset(x, y))
    }
}

@Composable
private fun Numerals(boxPx: Float, ringPx: Float, startup: Float) {
    val density = LocalDensity.current
    val radius = ringPx * 0.401f
    val bandLit = LfaMath.ringJoin(startup) > 0.55f
    Box(Modifier.fillMaxSize()) {
        for (i in 0..LfaMath.SCALE_MAX) {
            val reveal = LfaMath.dotReveal(startup, i * 5, LfaMath.TICK_COUNT)
            val rad = Math.toRadians(LfaMath.needleDegrees(i * 1000f).toDouble())
            val x = boxPx / 2f + cos(rad).toFloat() * radius
            val y = boxPx / 2f + sin(rad).toFloat() * radius
            val onRed = i >= 6
            Text(
                text = i.toString(),
                color = when {
                    !bandLit -> Color.White
                    onRed -> Color.White
                    else -> Color(0xFF102028)
                },
                fontSize = (ringPx / density.density / 16.4f).sp,
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif,
                modifier = Modifier.graphicsLayer {
                    translationX = x - size.width / 2f
                    translationY = y - size.height / 2f
                    alpha = reveal
                },
            )
        }
    }
}

@Composable
private fun CenterReadout(
    reading: ClusterReading,
    ev: Boolean,
    boxPx: Float,
    ringPx: Float,
    startup: Float,
    density: Density,
) {
    val glow = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.4f else 0f)
    val unit = ringPx / density.density
    val speedSp = (unit / 5.6f).sp
    val gearSp = (unit / 6.4f).sp
    val smallSp = (unit / 28f).sp
    val gear = if (reading.speedKmh < 1f && reading.gear == "P") "P" else reading.gear
    Column(
        Modifier.fillMaxSize().graphicsLayer { alpha = glow },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(with(density) { (boxPx * 0.175f).toDp() }))
        Text(
            reading.speedKmh.roundToInt().toString(),
            color = Color.White,
            fontSize = speedSp,
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.SansSerif,
        )
        Text("km/h", color = Muted, fontSize = smallSp)
        Spacer(Modifier.height(with(density) { (ringPx * 0.010f).toDp() }))
        Box(
            Modifier
                .width(with(density) { (ringPx * 0.16f).toDp() })
                .height(1.dp)
                .background(Color(0xFF5C6770)),
        )
        Spacer(Modifier.height(with(density) { (ringPx * 0.016f).toDp() }))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((unit / 42f).dp)) {
            val shown = if (ev) "EV" else gear
            if (shown != "R") ShiftMark("R", false, smallSp)
            if (shown != "N") ShiftMark("N", false, smallSp)
            Text(
                shown,
                color = if (ev) Color(0xFF9DFFD0) else Color.White,
                fontSize = gearSp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.SansSerif,
            )
            if (shown != "D" && shown != "EV") ShiftMark("D", false, smallSp)
            CarMark(ev, with(density) { (ringPx * 0.055f).toDp() })
        }
        if (ev) {
            Text("ENGINE OFF", color = Muted, fontSize = smallSp)
            Spacer(Modifier.height(with(density) { (ringPx * 0.006f).toDp() }))
            PowerMeter(reading.packKw, ringPx, density)
            Text("CHG     ECO     PWR", color = Cyan, fontSize = (unit / 48f).sp)
            Spacer(Modifier.height(with(density) { (ringPx * 0.028f).toDp() }))
        } else {
            Spacer(Modifier.height(with(density) { (ringPx * 0.014f).toDp() }))
            Box(
                Modifier
                    .width(with(density) { (ringPx * 0.22f).toDp() })
                    .height(1.dp)
                    .background(Color(0xFF4A5560)),
            )
        }
        Spacer(Modifier.height(with(density) { (ringPx * 0.008f).toDp() }))
        Text("${reading.odometerKm.roundToInt()} km", color = Silver, fontSize = smallSp)
        Spacer(Modifier.height(with(density) { (ringPx * 0.028f).toDp() }))
        Spacer(Modifier.weight(1f))
        Text(
            "×1000 RPM",
            color = Color(0xFF8E98A2),
            fontSize = (unit / 36f).sp,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(bottom = with(density) { (boxPx * 0.118f).toDp() }),
        )
    }
}

@Composable
private fun CarMark(ev: Boolean, size: androidx.compose.ui.unit.Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val tint = if (ev) Color(0xFF9DFFD0) else Color(0xFFD5DEE6)
        val body = Path().apply {
            moveTo(s * 0.08f, s * 0.62f)
            lineTo(s * 0.22f, s * 0.62f)
            lineTo(s * 0.32f, s * 0.40f)
            lineTo(s * 0.68f, s * 0.40f)
            lineTo(s * 0.82f, s * 0.62f)
            lineTo(s * 0.94f, s * 0.62f)
            lineTo(s * 0.94f, s * 0.74f)
            lineTo(s * 0.08f, s * 0.74f)
            close()
        }
        drawPath(body, tint)
        drawCircle(Color(0xFF05070A), radius = s * 0.08f, center = Offset(s * 0.30f, s * 0.76f))
        drawCircle(Color(0xFF05070A), radius = s * 0.08f, center = Offset(s * 0.72f, s * 0.76f))
    }
}

@Composable
private fun ShiftMark(label: String, active: Boolean, size: androidx.compose.ui.unit.TextUnit) {
    Text(
        label,
        color = if (active) Color.White else Muted,
        fontSize = size,
        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
    )
}

@Composable
private fun SideGauges(
    reading: ClusterReading,
    centerX: Float,
    centerY: Float,
    diameter: Float,
    leftAlpha: Float,
    rightAlpha: Float,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val outer = diameter / 2f
    val gaugeR = outer * GAUGE_RADIUS
    val coolant = reading.coolantC ?: 0f
    val fuel = reading.fuelPct ?: 0f
    val soc = reading.soc ?: 0f
    val volts = reading.volts ?: 0f
    val scaleR = gaugeR + outer * 0.062f
    val valueR = gaugeR + outer * 0.128f
    val iconR = gaugeR + outer * 0.118f
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            if (leftAlpha > 0.02f) {
                drawSideHousing(centerX, centerY, gaugeR, 100f, 160f, leftAlpha)
                drawBarGauge(centerX, centerY, gaugeR, 200f, 56f, ((coolant - 40f) / 80f), leftAlpha, hotEnd = true)
                drawBarGauge(centerX, centerY, gaugeR, 104f, 52f, fuel / 100f, leftAlpha, hotEnd = false)
                drawGaugeIcon(centerX, centerY, iconR, 246f, leftAlpha, IconKind.COOLANT)
                drawGaugeIcon(centerX, centerY, iconR, 112f, leftAlpha, IconKind.FUEL)
            }
            if (rightAlpha > 0.02f) {
                drawSideHousing(centerX, centerY, gaugeR, 280f, 160f, rightAlpha)
                drawBarGauge(centerX, centerY, gaugeR, 284f, 56f, soc / 100f, rightAlpha, hotEnd = false, fillFromEnd = true)
                drawBarGauge(centerX, centerY, gaugeR, 24f, 52f, ((volts - 11f) / 4f), rightAlpha, hotEnd = false, lowWarn = volts < 12.1f, fillFromEnd = true)
                drawGaugeIcon(centerX, centerY, iconR, 294f, rightAlpha, IconKind.SOC)
                drawGaugeIcon(centerX, centerY, iconR, 68f, rightAlpha, IconKind.VOLT)
            }
        }
        if (leftAlpha > 0.02f) {
            GaugeLabel("120", centerX, centerY, scaleR, 258f, density, leftAlpha)
            GaugeLabel("40", centerX, centerY, scaleR, 198f, density, leftAlpha)
            GaugeLabel(reading.coolantC?.let { "${it.roundToInt()}°C" } ?: "—", centerX, centerY, valueR, 220f, density, leftAlpha, strong = true)
            GaugeLabel("1/1", centerX, centerY, scaleR, 158f, density, leftAlpha)
            GaugeLabel("E", centerX, centerY, scaleR, 102f, density, leftAlpha)
            GaugeLabel(reading.fuelPct?.let { "${it.roundToInt()}%" } ?: "—", centerX, centerY, valueR, 138f, density, leftAlpha, strong = true)
        }
        if (rightAlpha > 0.02f) {
            GaugeLabel("100", centerX, centerY, scaleR, 282f, density, rightAlpha)
            GaugeLabel("0", centerX, centerY, scaleR, 342f, density, rightAlpha)
            GaugeLabel(reading.soc?.let { "${it.roundToInt()}%" } ?: "—", centerX, centerY, valueR, 320f, density, rightAlpha, strong = true)
            GaugeLabel("15", centerX, centerY, scaleR, 22f, density, rightAlpha)
            GaugeLabel("11", centerX, centerY, scaleR, 78f, density, rightAlpha)
            GaugeLabel(reading.volts?.let { "%.1fV".format(it) } ?: "—", centerX, centerY, valueR, 42f, density, rightAlpha, strong = true)
        }
    }
}

private enum class IconKind { COOLANT, FUEL, SOC, VOLT }

private fun DrawScope.drawSideHousing(cx: Float, cy: Float, radius: Float, start: Float, sweep: Float, alpha: Float) {
    drawArc(
        Housing.copy(alpha = 0.92f * alpha),
        start,
        sweep,
        false,
        Offset(cx - radius, cy - radius),
        Size(radius * 2f, radius * 2f),
        style = Stroke(radius * 0.070f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawBarGauge(
    cx: Float,
    cy: Float,
    radius: Float,
    start: Float,
    sweep: Float,
    fraction: Float,
    alpha: Float,
    hotEnd: Boolean,
    lowWarn: Boolean = false,
    fillFromEnd: Boolean = false,
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val bar = radius * 0.038f
    drawArc(Track.copy(alpha = 0.95f * alpha), start, sweep, false, topLeft, arcSize, style = Stroke(bar, cap = StrokeCap.Butt))
    val t = fraction.coerceIn(0f, 1f)
    val fill = sweep * t
    if (fill > 0.6f) {
        val color = if (lowWarn) Amber else Color.White
        val fillStart = if (fillFromEnd) start + sweep - fill else start
        drawArc(color.copy(alpha = 0.98f * alpha), fillStart, fill, false, topLeft, arcSize, style = Stroke(bar, cap = StrokeCap.Butt))
    }
    if (hotEnd) {
        drawArc(RedZone.copy(alpha = 0.95f * alpha), start + sweep * 0.84f, sweep * 0.16f, false, topLeft, arcSize, style = Stroke(bar * 0.72f, cap = StrokeCap.Butt))
    }
}

private fun DrawScope.drawGaugeIcon(cx: Float, cy: Float, radius: Float, deg: Float, alpha: Float, kind: IconKind) {
    val rad = Math.toRadians(deg.toDouble())
    val p = Offset(cx + cos(rad).toFloat() * radius * 1.02f, cy + sin(rad).toFloat() * radius * 1.02f)
    val s = radius * 0.11f
    val tint = Silver.copy(alpha = 0.92f * alpha)
    when (kind) {
        IconKind.COOLANT -> {
            drawLine(tint, Offset(p.x, p.y - s * 0.45f), Offset(p.x, p.y + s * 0.10f), strokeWidth = s * 0.16f, cap = StrokeCap.Round)
            drawCircle(tint, radius = s * 0.22f, center = Offset(p.x, p.y + s * 0.28f), style = Stroke(s * 0.12f))
        }
        IconKind.FUEL -> {
            drawRoundRect(tint, Offset(p.x - s * 0.28f, p.y - s * 0.32f), Size(s * 0.42f, s * 0.62f), CornerRadius(s * 0.06f), style = Stroke(s * 0.10f))
            drawLine(tint, Offset(p.x + s * 0.14f, p.y - s * 0.10f), Offset(p.x + s * 0.32f, p.y - s * 0.28f), strokeWidth = s * 0.10f, cap = StrokeCap.Round)
        }
        IconKind.SOC -> {
            drawRoundRect(tint, Offset(p.x - s * 0.34f, p.y - s * 0.20f), Size(s * 0.58f, s * 0.40f), CornerRadius(s * 0.05f), style = Stroke(s * 0.10f))
            drawRect(tint, Offset(p.x + s * 0.24f, p.y - s * 0.08f), Size(s * 0.10f, s * 0.16f))
        }
        IconKind.VOLT -> {
            val bolt = Path().apply {
                moveTo(p.x + s * 0.08f, p.y - s * 0.40f)
                lineTo(p.x - s * 0.16f, p.y + s * 0.02f)
                lineTo(p.x + s * 0.02f, p.y + s * 0.02f)
                lineTo(p.x - s * 0.06f, p.y + s * 0.40f)
                lineTo(p.x + s * 0.20f, p.y - s * 0.04f)
                lineTo(p.x + s * 0.02f, p.y - s * 0.04f)
                close()
            }
            drawPath(bolt, tint)
        }
    }
}

@Composable
private fun GaugeLabel(
    text: String,
    cx: Float,
    cy: Float,
    radius: Float,
    deg: Float,
    density: Density,
    alpha: Float,
    strong: Boolean = false,
) {
    val rad = Math.toRadians(deg.toDouble())
    val x = cx + cos(rad).toFloat() * radius
    val y = cy + sin(rad).toFloat() * radius
    Text(
        text,
        color = if (strong) Silver else Muted,
        fontSize = if (strong) 13.sp else 11.sp,
        fontFamily = FontFamily.SansSerif,
        modifier = Modifier.graphicsLayer {
            translationX = x - size.width / 2f
            translationY = y - size.height / 2f
            this.alpha = alpha
        },
    )
}

@Composable
private fun BottomStrip(reading: ClusterReading, alpha: Float, modifier: Modifier) {
    Row(
        modifier.graphicsLayer { this.alpha = alpha }.fillMaxWidth().padding(horizontal = 28.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(reading.outsideC?.let { "OUT ${it.roundToInt()}°C" } ?: "OUT —", color = Muted, fontSize = 13.sp)
        Text(reading.clock, color = Silver, fontSize = 13.sp)
        Text(reading.inverterC?.let { "INV ${it.roundToInt()}°C" } ?: "INV —", color = Muted, fontSize = 13.sp)
    }
}

@Composable
private fun MenuPanel(
    reading: ClusterReading,
    menu: ClusterMenu,
    landscape: Boolean,
    onMenu: ((ClusterMenu) -> Unit)?,
    onClassic: (() -> Unit)?,
    modifier: Modifier,
) {
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val path = Path().apply {
                moveTo(0f, 0f)
                lineTo(size.width * 0.46f, 0f)
                quadraticTo(size.width * 1.02f, size.height * 0.50f, size.width * 0.46f, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(path, Color(0xF2080B10))
            drawPath(path, Color(0xFF2C3640), style = Stroke(1.4f))
        }
        Column(
            Modifier.fillMaxSize().padding(
                start = 18.dp,
                top = if (landscape) 18.dp else 28.dp,
                end = 48.dp,
                bottom = 14.dp,
            ),
        ) {
            Text("Menu", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            ClusterMenu.entries.forEach { item ->
                val selected = item == menu
                Row(
                    Modifier
                        .fillMaxWidth(0.78f)
                        .padding(vertical = 1.dp)
                        .background(if (selected) MenuHi else Color(0xFF12181F))
                        .clickable(enabled = onMenu != null) { onMenu?.invoke(item) }
                        .padding(horizontal = 8.dp, vertical = if (landscape) 5.dp else 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LfaGlyph(menuIcon(item), if (selected) Color(0xFF101820) else Silver, size = 15.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        item.title,
                        color = if (selected) Color(0xFF101820) else Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(menuTrailing(item, reading), color = if (selected) Color(0xFF101820) else Muted, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(8.dp))
            if (menu != ClusterMenu.DASHBOARD) {
                MenuBody(reading, menu, onClassic)
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(0.70f), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(reading.clock, color = Muted, fontSize = 12.sp)
                Text("FUEL ${reading.fuelPct?.roundToInt() ?: "—"}%", color = Muted, fontSize = 12.sp)
            }
        }
    }
}

private fun menuTrailing(item: ClusterMenu, reading: ClusterReading): String = when (item) {
    ClusterMenu.DASHBOARD -> ""
    ClusterMenu.HYBRID -> if (reading.ev) "EV" else "${reading.rpm.roundToInt()}"
    ClusterMenu.BATTERY -> reading.healthScore?.toString() ?: "—"
    ClusterMenu.AUDIO -> "RTA"
    ClusterMenu.ALERTS -> reading.alerts.count { it.severity != "OK" }.toString()
    ClusterMenu.TRIP -> reading.tripKm?.let { "%.0f km".format(it) } ?: "—"
    ClusterMenu.SETTINGS -> ""
}

@Composable
private fun MenuBody(reading: ClusterReading, menu: ClusterMenu, onClassic: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth(0.76f)) {
        when (menu) {
            ClusterMenu.DASHBOARD -> Unit
            ClusterMenu.HYBRID -> {
                Info("ENGINE", if (reading.ev) "OFF · EV" else "${reading.rpm.roundToInt()} r/min")
                Info("MG1", reading.mg1Rpm?.let { "${it.roundToInt()} r/min" } ?: "—")
                Info("MG2", "${reading.mg2Rpm?.roundToInt() ?: "—"} r/min")
                Info("SOC", "${reading.soc?.let { "%.1f".format(it) } ?: "—"} %")
                Info("PACK", "${reading.packKw?.let { "%.1f".format(it) } ?: "—"} kW")
                Info("WHEELS", "${reading.speedKmh.roundToInt()} km/h")
            }
            ClusterMenu.BATTERY -> {
                Info("SCORE", "${reading.healthScore ?: "—"} / 100")
                Info("MIN / MAX", "${fmt(reading.blockMin)} / ${fmt(reading.blockMax)} V")
                Info("DELTA", "${fmt(reading.blockDelta)} V")
                BlockStrip(reading.blocks)
            }
            ClusterMenu.AUDIO -> {
                Info("STAGE", "Stage 1 · head unit")
                Info("TARGET", "Rock / metal")
                RtaMini(reading)
                Info("ADVICE", reading.audioAdvice)
            }
            ClusterMenu.ALERTS -> reading.alerts.forEach { alert ->
                val color = when (alert.severity) {
                    "HIGH" -> RedZone
                    "WATCH" -> Amber
                    else -> Color(0xFF7DFFB3)
                }
                Text("${alert.severity}  ${alert.title}", color = color, fontSize = 12.sp)
                Text(alert.detail, color = Muted, fontSize = 11.sp)
            }
            ClusterMenu.TRIP -> {
                Info("DISTANCE", "${reading.tripKm?.let { "%.1f".format(it) } ?: "—"} km")
                Info("TIME", "${reading.tripMin ?: "—"} min")
                Info("EV SHARE", "${reading.evShare?.roundToInt() ?: "—"} %")
                Info("FUEL RATE", "${reading.fuelRate?.let { "%.1f".format(it) } ?: "—"} L/h")
                Info("12 V", "${reading.volts?.let { "%.2f".format(it) } ?: "—"} V")
            }
            ClusterMenu.SETTINGS -> {
                Info("THEME", "LFA cluster")
                Info("SCALE", "0–8 ×1000 · redline 6,000")
                if (onClassic != null) {
                    Text(
                        "Switch to classic UI",
                        color = MenuHi,
                        fontSize = 14.sp,
                        modifier = Modifier.clickable(onClick = onClassic).padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Muted, fontSize = 12.sp)
        Text(value, color = Silver, fontSize = 12.sp)
    }
}

@Composable
private fun BlockStrip(blocks: List<Float>) {
    Canvas(Modifier.fillMaxWidth().height(34.dp)) {
        if (blocks.isEmpty()) return@Canvas
        val barW = size.width / blocks.size
        blocks.forEachIndexed { index, v ->
            val bh = ((v - 14.2f) / 0.4f * size.height).coerceIn(4f, size.height)
            drawRect(
                if (v == blocks.min() || v == blocks.max()) Amber else Cyan,
                Offset(index * barW + 1f, size.height - bh),
                Size(barW - 2f, bh),
            )
        }
    }
}

@Composable
private fun RtaMini(reading: ClusterReading) {
    Canvas(Modifier.fillMaxWidth().height(40.dp)) {
        val mid = size.height / 2f
        fun y(db: Float) = mid - db / 4f * mid * 0.8f
        val measured = Path()
        val target = Path()
        reading.rtaDb.forEachIndexed { i, db ->
            val x = size.width * (i + 0.5f) / reading.rtaDb.size
            if (i == 0) measured.moveTo(x, y(db)) else measured.lineTo(x, y(db))
            val t = reading.targetDb.getOrElse(i) { 0f }
            if (i == 0) target.moveTo(x, y(t)) else target.lineTo(x, y(t))
        }
        drawPath(target, Muted, style = Stroke(2f))
        drawPath(measured, Cyan, style = Stroke(3f))
    }
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = a.alpha + (b.alpha - a.alpha) * u,
    )
}

private fun fmt(v: Float?) = v?.let { "%.2f".format(it) } ?: "—"
