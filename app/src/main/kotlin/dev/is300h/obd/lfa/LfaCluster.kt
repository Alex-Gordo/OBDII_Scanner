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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.cluster.LfaMath
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private val Ink = Color(0xFF000000)
private val Silver = Color(0xFFF4F7FA)
private val Muted = Color(0xFFAEB6BE)
private val Caption = Color(0xFFAEB6BE)
private val NeedleCore = Color(0xFFF2F8FA)
private val RedDeep = Color(0xFFC22912)
private val RedGlow = Color(0xFFEB8844)
private val Amber = Color(0xFFFF8A2A)
private val Cyan = Color(0xFFB7E7FF)
private val MenuHi = Color(0xFFF4F7FA)

/** Side-gauge arc radius, in outer-bezel radii. */
private const val GAUGE_R = 1.34f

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
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val slide = pose.slide.coerceIn(0f, 1.35f)
        val menuOpen = slide > 0.04f && pose.menu != ClusterMenu.DASHBOARD

        // Ring stays the same size in the menu state. Side gauges reach about 1.48 R.
        val diameter = if (landscape) h * 0.57f else w * 0.62f
        val radius = diameter / 2f
        val gaugeExtent = radius * 1.48f
        val margin = with(density) { 8.dp.toPx() }

        val centerY = if (landscape) {
            h * 0.48f
        } else {
            gaugeExtent + margin + h * 0.01f
        }
        val restX = w * 0.50f
        val menuX = if (landscape) {
            val panel = w * 0.38f
            val minX = panel + radius * 1.02f
            val maxX = w - gaugeExtent - margin
            ((minX + maxX) / 2f).coerceIn(minX, maxX.coerceAtLeast(minX))
        } else {
            // Portrait menu keeps the ring in the upper half and slides it only a little.
            (w * 0.56f).coerceAtMost(w - gaugeExtent - margin)
        }
        val centerX = lerp(restX, menuX, slide.coerceAtMost(1.15f) / 1.15f * if (slide > 1f) 1.15f else slide)
        val placedX = if (slide <= 1f) lerp(restX, menuX, slide) else lerp(menuX, menuX + (menuX - restX) * 0.08f, (slide - 1f) / 0.28f)

        val sideReveal = LfaMath.sideGaugeReveal(pose.startup)
        val wings = sideReveal

        if (menuOpen) {
            if (landscape) {
                MenuPanel(
                    reading = reading,
                    menu = pose.menu,
                    landscape = true,
                    onMenu = onMenu,
                    onClassic = onClassic,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(maxWidth * 0.38f)
                        .graphicsLayer { alpha = slide.coerceIn(0f, 1f) },
                )
            }
        }

        if (wings > 0.02f) {
            SideGauges(
                reading = reading,
                centerX = placedX,
                centerY = centerY,
                radius = radius,
                alpha = wings,
                modifier = Modifier.fillMaxSize(),
            )
        }

        val blur = pose.blur.coerceIn(0f, 1f)
        if (blur > 0.04f) {
            TachAssembly(reading, pose, diameter, placedX - blur * 18f, centerY, alpha = 0.16f * blur)
        }
        TachAssembly(reading, pose, diameter, placedX, centerY, alpha = 1f)

        if (!landscape && !menuOpen) {
            PortraitInfo(
                reading = reading,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = with(density) { (centerY + gaugeExtent + margin).toDp() },
                        bottom = 28.dp,
                    ),
            )
        }

        if (!landscape && menuOpen) {
            MenuPanel(
                reading = reading,
                menu = pose.menu,
                landscape = false,
                onMenu = onMenu,
                onClassic = onClassic,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = with(density) { (centerY + gaugeExtent + margin).toDp() })
                    .fillMaxHeight()
                    .graphicsLayer { alpha = slide.coerceIn(0f, 1f) },
            )
        }

        if (!menuOpen && sideReveal > 0.2f) {
            BottomStrip(
                reading = reading,
                alpha = sideReveal,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = if (landscape) 10.dp else 8.dp),
            )
        }
    }
}

@Composable
private fun TachAssembly(
    reading: ClusterReading,
    pose: ClusterPose,
    diameter: Float,
    centerX: Float,
    centerY: Float,
    alpha: Float,
) {
    val density = LocalDensity.current
    val boxPx = diameter * 1.06f
    val boxDp = with(density) { boxPx.toDp() }
    val left = with(density) { (centerX - boxPx / 2f).toDp() }
    val top = with(density) { (centerY - boxPx / 2f).toDp() }
    val target = pose.needleRpm ?: reading.rpm
    val shownRpm = if (pose.startup < 1f && pose.needleRpm == null) {
        LfaMath.startupNeedleRpm(pose.startup, reading.rpm)
    } else {
        target
    }
    val ev = reading.ev && pose.startup >= 0.98f
    Box(Modifier.offset(left, top).size(boxDp).graphicsLayer { this.alpha = alpha }) {
        Canvas(Modifier.fillMaxSize()) {
            drawDial(shownRpm, ev, pose.startup)
        }
        CenterStack(reading, ev, boxPx, diameter, pose.startup, density)
        Numerals(boxPx, diameter, pose.startup)
    }
}

private fun DrawScope.drawDial(rpm: Float, ev: Boolean, startup: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f / 1.06f
    val join = LfaMath.ringJoin(startup)
    val faceReveal = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.35f else 0f)

    drawCircle(Color.Black, radius = radius, center = c, alpha = faceReveal)

    drawStartupDots(c, radius, startup, join)

    if (join > 0.02f) {
        // Numeral band: black at 0.64 R, bright core 0.78–0.82 R, fade by 0.86 R.
        drawCircle(
            brush = Brush.radialGradient(
                0.00f to Color.Black,
                0.64f to Color.Black,
                0.70f to Color(0xFF6E7680),
                0.74f to Color(0xFFD9DDE5),
                0.78f to Color.White,
                0.82f to Color.White,
                0.86f to Color(0xFFAEB4B8),
                0.90f to Color(0xFF1A1D20),
                1.00f to Color(0xFF1A1D20),
                center = c,
                radius = radius,
            ),
            radius = radius * 0.995f,
            center = c,
            alpha = join,
        )
        drawCircle(Color.White.copy(alpha = 0.22f * join), radius = radius * 0.80f, center = c, style = Stroke(radius * 0.045f))

        for (i in 0..40) {
            val rpmTick = i * (LfaMath.RPM_MAX / 40f)
            val major = i % 5 == 0
            val rad = Math.toRadians(LfaMath.needleDegrees(rpmTick).toDouble())
            val innerR = radius * if (major) 0.745f else 0.765f
            val outerR = radius * 0.845f
            drawLine(
                Color(0xFF1A1F24).copy(alpha = 0.80f * join),
                Offset(c.x + cos(rad).toFloat() * innerR, c.y + sin(rad).toFloat() * innerR),
                Offset(c.x + cos(rad).toFloat() * outerR, c.y + sin(rad).toFloat() * outerR),
                strokeWidth = if (major) radius * 0.008f else radius * 0.004f,
            )
        }

        // Red zone sits on the outer rim, 0.90–1.00 R, from 6 to 8.
        val redStart = LfaMath.needleDegrees(LfaMath.REDLINE)
        val redSweep = LfaMath.needleDegrees(LfaMath.RPM_MAX) - redStart
        val rimR = radius * 0.945f
        drawArc(
            brush = Brush.sweepGradient(
                0f to RedDeep,
                0.55f to RedGlow,
                1f to Color(0xFFE9A06B),
                center = c,
            ),
            startAngle = redStart,
            sweepAngle = redSweep,
            useCenter = false,
            topLeft = Offset(c.x - rimR, c.y - rimR),
            size = Size(rimR * 2f, rimR * 2f),
            style = Stroke(width = radius * 0.085f, cap = StrokeCap.Butt),
            alpha = join,
        )

        // Machined bezel.
        drawCircle(
            brush = Brush.sweepGradient(
                0.00f to Color(0xFF1A1D20),
                0.12f to Color(0xFFC8CDD2),
                0.22f to Color(0xFF5A6066),
                0.40f to Color(0xFF1A1D20),
                0.58f to Color(0xFFFFFFFF),
                0.72f to Color(0xFF5A6066),
                0.88f to Color(0xFFC8CDD2),
                1.00f to Color(0xFF1A1D20),
                center = c,
            ),
            radius = radius * 0.985f,
            center = c,
            style = Stroke(radius * 0.028f),
            alpha = join,
        )

        for (mark in 0..LfaMath.SCALE_MAX) {
            val rad = Math.toRadians(LfaMath.needleDegrees(mark * 1000f).toDouble())
            val dot = Offset(c.x + cos(rad).toFloat() * radius * 1.055f, c.y + sin(rad).toFloat() * radius * 1.055f)
            drawCircle(Color.White.copy(alpha = 0.9f * join), radius = radius * 0.010f, center = dot)
        }
    }

    val needleAlpha = when {
        startup < 0.04f -> 0f
        ev -> 0f
        else -> 1f
    }
    if (needleAlpha > 0f) {
        drawNeedle(c, radius, if (startup < 0.58f) 0f else rpm, needleAlpha)
    }
}

private fun DrawScope.drawStartupDots(c: Offset, radius: Float, startup: Float, join: Float) {
    if (join >= 0.98f) return
    val count = 48
    for (i in 0 until count) {
        val reveal = LfaMath.dotReveal(startup, i, count)
        if (reveal <= 0f) continue
        val deg = -90f + 360f * i / count
        val rad = Math.toRadians(deg.toDouble())
        val mid = Offset(c.x + cos(rad).toFloat() * radius * 0.80f, c.y + sin(rad).toFloat() * radius * 0.80f)
        drawCircle(Color.White.copy(alpha = 0.28f * reveal * (1f - join)), radius = radius * 0.028f, center = mid)
        drawCircle(Color.White.copy(alpha = 0.95f * reveal * (1f - join * 0.7f)), radius = radius * 0.012f, center = mid)
    }
}

/** Radial blade through the ring centre. Tip at 0.86 R, constant length. */
private fun DrawScope.drawNeedle(c: Offset, radius: Float, rpm: Float, alpha: Float) {
    val deg = LfaMath.needleDegrees(rpm)
    val inner = radius * 0.02f
    val tip = radius * 0.86f
    val hubW = radius * 0.042f
    val tipW = radius * 0.012f
    rotate(deg, c) {
        val glow = Path().apply {
            moveTo(c.x + inner, c.y - hubW * 0.85f)
            lineTo(c.x + tip, c.y - tipW * 0.9f)
            lineTo(c.x + tip, c.y + tipW * 0.9f)
            lineTo(c.x + inner, c.y + hubW * 0.85f)
            close()
        }
        drawPath(glow, Color(0x66EAF3F5).copy(alpha = 0.45f * alpha))
        val blade = Path().apply {
            moveTo(c.x + inner, c.y - hubW / 2f)
            lineTo(c.x + tip, c.y - tipW / 2f)
            lineTo(c.x + tip, c.y + tipW / 2f)
            lineTo(c.x + inner, c.y + hubW / 2f)
            close()
        }
        drawPath(blade, NeedleCore.copy(alpha = alpha))
    }
}

@Composable
private fun Numerals(boxPx: Float, diameter: Float, startup: Float) {
    val density = LocalDensity.current
    val radius = diameter / 2f
    val numeralR = radius * 0.70f
    val fontPx = radius * 0.11f
    val bandLit = LfaMath.ringJoin(startup) > 0.55f
    Box(Modifier.fillMaxSize()) {
        for (i in 0..LfaMath.SCALE_MAX) {
            val reveal = if (bandLit) 1f else LfaMath.dotReveal(startup, i * 5, LfaMath.TICK_COUNT)
            val rad = Math.toRadians(LfaMath.needleDegrees(i * 1000f).toDouble())
            val x = boxPx / 2f + cos(rad).toFloat() * numeralR
            val y = boxPx / 2f + sin(rad).toFloat() * numeralR
            Text(
                text = i.toString(),
                color = Color.White,
                fontSize = with(density) { fontPx.toSp() },
                fontStyle = FontStyle.Italic,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.SansSerif,
                style = TextStyle(shadow = Shadow(Color(0x991A1F24), Offset(1.2f, 1.2f), 2.2f)),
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
private fun CenterStack(
    reading: ClusterReading,
    ev: Boolean,
    boxPx: Float,
    diameter: Float,
    startup: Float,
    density: Density,
) {
    val radius = diameter / 2f
    val glow = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.4f else 0f)
    val cx = boxPx / 2f
    val cy = boxPx / 2f
    fun yOf(rFrac: Float) = cy + radius * rFrac
    val speedH = radius * 0.215f
    // Text layout sits above the glyph cap, so the box starts a little higher than -0.47 R.
    val speedTop = yOf(-0.545f)
    val gear = if (reading.speedKmh < 1f && reading.gear == "P") "P" else reading.gear

    Box(Modifier.fillMaxSize().graphicsLayer { alpha = glow }) {
        Text(
            reading.speedKmh.roundToInt().toString(),
            color = Color.White,
            fontSize = with(density) { (speedH * 1.28f).toSp() },
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.SansSerif,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = with(density) { speedTop.toDp() }),
        )
        Text(
            "km/h",
            color = Muted,
            fontSize = with(density) { (radius * 0.045f).toSp() },
            modifier = Modifier.align(Alignment.TopCenter).offset(y = with(density) { yOf(-0.24f).toDp() }),
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = with(density) { yOf(-0.145f).toDp() })
                .width(with(density) { (radius * 0.28f).toDp() })
                .height(1.dp)
                .background(Color(0xFF8E98A2)),
        )
        Row(
            Modifier.align(Alignment.TopCenter).offset(y = with(density) { yOf(-0.08f).toDp() }),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val shown = if (ev) "EV" else gear
            if (shown != "R") ShiftMark("R")
            if (shown != "N") ShiftMark("N")
            Text(
                shown,
                color = if (ev) Color(0xFF9DFFD0) else Color.White,
                fontSize = with(density) { (radius * 0.16f).toSp() },
                fontWeight = FontWeight.Medium,
            )
            if (shown != "D" && shown != "EV") ShiftMark("D")
        }
        if (ev) {
            Text(
                "ENGINE OFF",
                color = Muted,
                fontSize = with(density) { (radius * 0.040f).toSp() },
                modifier = Modifier.align(Alignment.TopCenter).offset(y = with(density) { yOf(0.12f).toDp() }),
            )
            PowerMeter(
                reading.packKw,
                radius,
                Modifier.align(Alignment.TopCenter).offset(y = with(density) { yOf(0.20f).toDp() }),
            )
        } else {
            // Hub sits under the gear, above the odometer: +0.12 to +0.20 R.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = with(density) { yOf(0.12f).toDp() })
                    .width(with(density) { (radius * 0.28f).toDp() })
                    .height(with(density) { (radius * 0.08f).toDp() })
                    .background(Color.White, androidx.compose.foundation.shape.RoundedCornerShape(50)),
            )
        }
        Text(
            "${reading.odometerKm.roundToInt()} km",
            color = Silver,
            fontSize = with(density) { (radius * 0.042f).toSp() },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(
                    x = with(density) { (radius * 0.06f).toDp() },
                    y = with(density) { yOf(0.345f).toDp() },
                ),
        )
        Text(
            "×1000 RPM",
            color = Color(0xFF8E98A2),
            fontSize = with(density) { (radius * 0.032f).toSp() },
            fontStyle = FontStyle.Italic,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = with(density) { yOf(0.90f).toDp() }),
        )
    }
}

@Composable
private fun Plate(cx: Float, top: Float, width: Float, height: Float, density: Density) {
    Box(
        Modifier
            .offset(
                x = with(density) { (cx - width / 2f).toDp() },
                y = with(density) { top.toDp() },
            )
            .width(with(density) { width.toDp() })
            .height(with(density) { height.toDp() })
            .background(Color.Black.copy(alpha = 0.92f)),
    )
}

@Composable
private fun PowerMeter(packKw: Float?, radius: Float, modifier: Modifier) {
    val density = LocalDensity.current
    Canvas(
        modifier
            .width(with(density) { (radius * 0.42f).toDp() })
            .height(with(density) { (radius * 0.06f).toDp() }),
    ) {
        val stroke = size.height * 0.42f
        val y = size.height * 0.55f
        drawLine(Color(0xFF3DDC97), Offset(size.width * 0.04f, y), Offset(size.width * 0.34f, y), stroke, StrokeCap.Butt)
        drawLine(Cyan, Offset(size.width * 0.36f, y), Offset(size.width * 0.64f, y), stroke, StrokeCap.Butt)
        drawLine(Amber, Offset(size.width * 0.66f, y), Offset(size.width * 0.96f, y), stroke, StrokeCap.Butt)
        val t = ((LfaMath.powerFraction(packKw) + 1f) * 0.5f).coerceIn(0f, 1f)
        drawCircle(Color.White, radius = size.height * 0.28f, center = Offset(size.width * t, y))
    }
}

@Composable
private fun ShiftMark(label: String) {
    Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 2.dp))
}

@Composable
private fun SideGauges(
    reading: ClusterReading,
    centerX: Float,
    centerY: Float,
    radius: Float,
    alpha: Float,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val gaugeR = radius * GAUGE_R
    val coolant = reading.coolantC ?: 0f
    val fuel = reading.fuelPct ?: 0f
    val soc = reading.soc ?: 0f
    val volts = reading.volts ?: 0f
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            drawHousing(centerX, centerY, gaugeR, 198f, 64f, alpha)
            drawHousing(centerX, centerY, gaugeR, 98f, 64f, alpha)
            drawHousing(centerX, centerY, gaugeR, 278f, 64f, alpha)
            drawHousing(centerX, centerY, gaugeR, 18f, 64f, alpha)
            drawSideArc(centerX, centerY, gaugeR, 200f, 56f, ((coolant - 40f) / 80f), alpha, hot = true)
            drawSideArc(centerX, centerY, gaugeR, 104f, 52f, fuel / 100f, alpha, hot = false)
            drawSideArc(centerX, centerY, gaugeR, 284f, 56f, soc / 100f, alpha, hot = false, fromEnd = true)
            drawSideArc(centerX, centerY, gaugeR, 24f, 52f, ((volts - 11f) / 4f), alpha, hot = false, fromEnd = true, warn = volts < 12.1f)
            drawTicks(centerX, centerY, gaugeR, 200f, 56f, alpha)
            drawTicks(centerX, centerY, gaugeR, 104f, 52f, alpha)
            drawTicks(centerX, centerY, gaugeR, 284f, 56f, alpha)
            drawTicks(centerX, centerY, gaugeR, 24f, 52f, alpha)
            drawIcon(centerX, centerY, radius * 1.16f, 228f, alpha, IconKind.COOLANT)
            drawIcon(centerX, centerY, radius * 1.16f, 130f, alpha, IconKind.FUEL)
            drawIcon(centerX, centerY, radius * 1.16f, 312f, alpha, IconKind.SOC)
            drawIcon(centerX, centerY, radius * 1.16f, 50f, alpha, IconKind.VOLT)
        }
        GaugeCaption("COOLANT", reading.coolantC?.let { "${it.roundToInt()}°C" } ?: "—", centerX, centerY, radius * 1.46f, 228f, density, alpha)
        GaugeCaption("FUEL", reading.fuelPct?.let { "${it.roundToInt()}%" } ?: "—", centerX, centerY, radius * 1.46f, 130f, density, alpha)
        GaugeCaption("HV BATT", reading.soc?.let { "${it.roundToInt()}%" } ?: "—", centerX, centerY, radius * 1.46f, 312f, density, alpha)
        GaugeCaption("12V BATT", reading.volts?.let { "%.1fV".format(it) } ?: "—", centerX, centerY, radius * 1.46f, 50f, density, alpha)
    }
}

private enum class IconKind { COOLANT, FUEL, SOC, VOLT }

private fun DrawScope.drawHousing(cx: Float, cy: Float, radius: Float, start: Float, sweep: Float, alpha: Float) {
    drawArc(
        Color(0xFF1A222C).copy(alpha = 0.95f * alpha),
        start,
        sweep,
        false,
        Offset(cx - radius, cy - radius),
        Size(radius * 2f, radius * 2f),
        style = Stroke(radius * 0.085f, cap = StrokeCap.Round),
    )
}

private fun DrawScope.drawSideArc(
    cx: Float,
    cy: Float,
    radius: Float,
    start: Float,
    sweep: Float,
    fraction: Float,
    alpha: Float,
    hot: Boolean,
    fromEnd: Boolean = false,
    warn: Boolean = false,
) {
    val topLeft = Offset(cx - radius, cy - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    val bar = radius * 0.028f
    drawArc(Color(0xFF3A4652).copy(alpha = alpha), start, sweep, false, topLeft, arcSize, style = Stroke(bar))
    val fill = sweep * fraction.coerceIn(0f, 1f)
    if (fill > 0.5f) {
        val fillStart = if (fromEnd) start + sweep - fill else start
        drawArc((if (warn) Amber else Color.White).copy(alpha = alpha), fillStart, fill, false, topLeft, arcSize, style = Stroke(bar))
    }
    if (hot) {
        drawArc(RedDeep.copy(alpha = alpha), start + sweep * 0.84f, sweep * 0.16f, false, topLeft, arcSize, style = Stroke(bar * 0.7f))
    }
}

private fun DrawScope.drawTicks(cx: Float, cy: Float, radius: Float, start: Float, sweep: Float, alpha: Float) {
    for (i in 0..4) {
        val deg = start + sweep * i / 4f
        val rad = Math.toRadians(deg.toDouble())
        val inner = radius + radius * 0.02f
        val outer = radius + radius * 0.055f
        drawLine(
            Color.White.copy(alpha = 0.75f * alpha),
            Offset(cx + cos(rad).toFloat() * inner, cy + sin(rad).toFloat() * inner),
            Offset(cx + cos(rad).toFloat() * outer, cy + sin(rad).toFloat() * outer),
            strokeWidth = radius * 0.008f,
        )
    }
}

private fun DrawScope.drawIcon(cx: Float, cy: Float, radius: Float, deg: Float, alpha: Float, kind: IconKind) {
    val rad = Math.toRadians(deg.toDouble())
    val p = Offset(cx + cos(rad).toFloat() * radius, cy + sin(rad).toFloat() * radius)
    val s = radius * 0.09f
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
private fun GaugeCaption(
    caption: String,
    value: String,
    cx: Float,
    cy: Float,
    radius: Float,
    deg: Float,
    density: Density,
    alpha: Float,
) {
    val rad = Math.toRadians(deg.toDouble())
    val x = cx + cos(rad).toFloat() * radius
    val y = cy + sin(rad).toFloat() * radius
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {
            translationX = x - size.width / 2f
            translationY = y - size.height / 2f
            this.alpha = alpha
        },
    ) {
        Text(caption, color = Caption, fontSize = 11.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PortraitInfo(reading: ClusterReading, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("HYBRID FLOW", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
        PowerFlowStrip(reading)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoCard("TRIP", "${reading.tripKm?.let { "%.1f".format(it) } ?: "—"} km", "EV ${reading.evShare?.roundToInt() ?: "—"}%", Modifier.weight(1f))
            InfoCard("FUEL", "${reading.consumption?.let { "%.1f".format(it) } ?: "—"} L/100", reading.fuelRate?.let { "%.1f L/h".format(it) } ?: "—", Modifier.weight(1f))
            InfoCard("HV BATT", "${reading.soc?.let { "%.0f".format(it) } ?: "—"}%", "Δ ${reading.blockDelta?.let { "%.2f".format(it) } ?: "—"} V", Modifier.weight(1f))
        }
        val active = reading.alerts.filter { it.severity != "OK" }
        if (active.isNotEmpty()) {
            Text(active.first().title, color = Amber, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PowerFlowStrip(reading: ClusterReading) {
    Canvas(Modifier.fillMaxWidth().height(72.dp)) {
        val labels = listOf("ENG", "MG1", "BATT", "MG2", "WHL")
        val values = listOf(
            if (reading.ev) "OFF" else "${reading.rpm.roundToInt()}",
            reading.mg1Rpm?.roundToInt()?.toString() ?: "—",
            reading.packKw?.let { "%.0f kW".format(it) } ?: "—",
            reading.mg2Rpm?.roundToInt()?.toString() ?: "—",
            "${reading.speedKmh.roundToInt()}",
        )
        val n = labels.size
        val slot = size.width / n
        for (i in 0 until n) {
            val x = slot * i + slot / 2f
            drawCircle(Color(0xFF1A222C), radius = size.height * 0.28f, center = Offset(x, size.height * 0.38f))
            if (i < n - 1) {
                drawLine(Cyan.copy(alpha = 0.7f), Offset(x + slot * 0.28f, size.height * 0.38f), Offset(x + slot * 0.72f, size.height * 0.38f), strokeWidth = 3f)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf(
            "ENG" to if (reading.ev) "OFF" else "${reading.rpm.roundToInt()}",
            "MG1" to (reading.mg1Rpm?.roundToInt()?.toString() ?: "—"),
            "BATT" to (reading.packKw?.let { "%.0f".format(it) } ?: "—"),
            "MG2" to (reading.mg2Rpm?.roundToInt()?.toString() ?: "—"),
            "WHL" to "${reading.speedKmh.roundToInt()}",
        ).forEach { (k, v) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(k, color = Muted, fontSize = 11.sp)
                Text(v, color = Color.White, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, value: String, detail: String, modifier: Modifier) {
    Column(modifier.background(Color(0xFF10161C)).padding(10.dp)) {
        Text(title, color = Muted, fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
        Text(detail, color = Caption, fontSize = 12.sp)
    }
}

@Composable
private fun BottomStrip(reading: ClusterReading, alpha: Float, modifier: Modifier) {
    Row(
        modifier.graphicsLayer { this.alpha = alpha }.fillMaxWidth().padding(horizontal = 20.dp),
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
    val list: @Composable () -> Unit = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Menu", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            ClusterMenu.entries.forEach { item ->
                val selected = item == menu
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .background(if (selected) MenuHi else Color(0xFF12181F))
                        .clickable(enabled = onMenu != null) { onMenu?.invoke(item) }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LfaGlyph(menuIcon(item), if (selected) Color(0xFF101820) else Silver, size = 24.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        item.title,
                        color = if (selected) Color(0xFF101820) else Color.White,
                        fontSize = 18.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
    Box(modifier.background(Color(0xF2080B10))) {
        if (landscape) {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.05f).fillMaxHeight()) { list() }
                Column(Modifier.weight(0.95f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    MenuBody(reading, menu, onClassic)
                }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1f).fillMaxHeight()) { list() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    MenuBody(reading, menu, onClassic)
                }
            }
        }
    }
}

@Composable
private fun MenuBody(reading: ClusterReading, menu: ClusterMenu, onClassic: (() -> Unit)?) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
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
                    "HIGH" -> RedDeep
                    "WATCH" -> Amber
                    else -> Color(0xFF7DFFB3)
                }
                Text("${alert.severity}  ${alert.title}", color = color, fontSize = 16.sp)
                Text(alert.detail, color = Muted, fontSize = 15.sp)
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
                        fontSize = 16.sp,
                        modifier = Modifier.clickable(onClick = onClassic).padding(top = 8.dp).heightIn(min = 56.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Info(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFF9AA3AD), fontSize = 15.sp)
        Text(value, color = Color.White, fontSize = 16.sp)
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

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t.coerceIn(0f, 1.2f)

private fun fmt(v: Float?) = v?.let { "%.2f".format(it) } ?: "—"
