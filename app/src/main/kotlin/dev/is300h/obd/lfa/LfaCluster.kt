package dev.is300h.obd.lfa

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.is300h.obd.cluster.LfaMath
import kotlin.math.abs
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
private val Ice = Color(0xFF8ED4F5)
private val SportGreen = Color(0xFF3DDC6A)
private val SportAmber = Color(0xFFFFB020)
private val SportRed = Color(0xFFFF3B2A)
private val MenuHi = Color(0xFFF4F7FA)
private val LampDim = Color(0xFF3A4652)

/** Side-gauge arc radius, in outer-bezel radii. */
private const val GAUGE_R = 1.34f

@Composable
fun LfaCluster(
    reading: ClusterReading,
    pose: ClusterPose,
    modifier: Modifier = Modifier,
    onMenu: ((ClusterMenu) -> Unit)? = null,
    onClassic: (() -> Unit)? = null,
    onSport: ((Boolean) -> Unit)? = null,
) {
    BoxWithConstraints(modifier.fillMaxSize().background(Ink)) {
        val landscape = maxWidth > maxHeight
        val density = LocalDensity.current
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val slide = pose.slide.coerceIn(-0.40f, 1.40f)
        val menuOpen = slide > 0.04f && pose.menu != ClusterMenu.DASHBOARD

        // Ring stays the same size in the menu state. Labels sit outside the side arcs.
        // Portrait dashboard shrinks ~28 dp so the cards and alerts can sit unclipped.
        // Portrait menu shrinks ~18 dp and leaves room for the warning-lamp row.
        val slideT = pose.slide.coerceIn(0f, 1f)
        val portraitShrink = with(density) { (28.dp.toPx() + (18.dp.toPx() - 28.dp.toPx()) * slideT) }
        val diameter = if (landscape) {
            h * 0.57f
        } else {
            (w * 0.62f - portraitShrink).coerceAtLeast(w * 0.52f)
        }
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
            landscapeMenuCenterX(w, radius, density)
        } else {
            // Portrait menu keeps the ring in the upper half and slides it only a little.
            (w * 0.56f).coerceAtMost(w - gaugeExtent - margin)
        }
        val placedX = restX + (menuX - restX) * slide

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
                    onSport = onSport,
                    sport = pose.sport,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(maxWidth * 0.48f)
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
                slide = if (landscape) slide.coerceIn(0f, 1f) else 0f,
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
                    .fillMaxHeight()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        top = with(density) { (centerY + radius * 1.58f + radius * 0.10f + 10.dp.toPx()).toDp() },
                        bottom = 36.dp,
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
                onSport = onSport,
                sport = pose.sport,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(
                        top = with(density) {
                            val lampBottom = centerY + radius * 1.58f + radius * 0.09f
                            val belowFuel = centerY + radius * 1.46f + 26.dp.toPx()
                            maxOf(lampBottom + 8.dp.toPx(), belowFuel).toDp()
                        },
                    )
                    .fillMaxHeight()
                    .graphicsLayer { alpha = slide.coerceIn(0f, 1f) },
            )
        }

        if (!menuOpen && sideReveal > 0.2f) {
            BottomStrip(
                reading = reading,
                alpha = sideReveal,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 18.dp),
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
    val measurer = rememberTextMeasurer(cacheSize = 32)
    Box(Modifier.offset(left, top).size(boxDp).graphicsLayer { this.alpha = alpha }) {
        Canvas(Modifier.fillMaxSize()) {
            // bezel -> black face -> band/ticks -> numerals -> redline rim -> needle -> plates -> text -> hub
            drawDial(pose.startup, pose.sport, shownRpm)
            drawNumerals(diameter / 2f, pose.startup, density, measurer, pose.sport)
            drawRedlineRim(pose.startup, shownRpm, pose.sport)
            val needleAlpha = when {
                pose.startup < 0.04f -> 0f
                ev -> 0f
                else -> 1f
            }
            if (needleAlpha > 0f) {
                drawNeedle(Offset(size.width / 2f, size.height / 2f), diameter / 2f, if (pose.startup < 0.58f) 0f else shownRpm, needleAlpha)
            }
            drawCenterStack(reading, ev, size.width, diameter, pose.startup, density, measurer)
        }
    }
}

private fun DrawScope.drawDial(startup: Float, sport: Boolean, rpm: Float) {
    val c = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f / 1.06f
    val join = LfaMath.ringJoin(startup)
    val faceReveal = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.35f else 0f)

    // Bezel, black face, band and ticks. Numerals, redline rim, needle, plates,
    // readout text, and the hub are painted by the caller after this.
    if (join > 0.02f) {
        if (sport) {
            drawCircle(Color.White.copy(alpha = join), radius = radius * 0.992f, center = c, style = Stroke(radius * 0.034f))
            drawCircle(Color(0xFFE8EEF2).copy(alpha = 0.55f * join), radius = radius * 0.968f, center = c, style = Stroke(radius * 0.010f))
        } else {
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
        }
    }

    drawCircle(Color.Black, radius = radius * 0.968f, center = c, alpha = faceReveal)
    drawStartupDots(c, radius, startup, join)

    if (join > 0.02f) {
        if (sport) {
            drawCircle(Color.White.copy(alpha = join), radius = radius * 0.955f, center = c)
            drawCircle(Color.Black, radius = radius * 0.70f, center = c)
            drawSportRevBand(c, radius, rpm, join)
        } else {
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
                radius = radius * 0.968f,
                center = c,
                alpha = join,
            )
            drawCircle(Color.White.copy(alpha = 0.22f * join), radius = radius * 0.80f, center = c, style = Stroke(radius * 0.045f))
        }

        val tick = Color(0xFF1A1F24)
        for (i in 0..40) {
            val rpmTick = i * (LfaMath.RPM_MAX / 40f)
            val major = i % 5 == 0
            val rad = Math.toRadians(LfaMath.needleDegrees(rpmTick).toDouble())
            // Sport ticks stay on the outer rim of the white band so they never cross the numerals.
            val innerR = if (sport) {
                radius * if (major) 0.888f else 0.902f
            } else {
                radius * if (major) 0.745f else 0.765f
            }
            val outerR = radius * if (sport) 0.948f else 0.845f
            drawLine(
                tick.copy(alpha = (if (sport) 0.88f else 0.80f) * join),
                Offset(c.x + cos(rad).toFloat() * innerR, c.y + sin(rad).toFloat() * innerR),
                Offset(c.x + cos(rad).toFloat() * outerR, c.y + sin(rad).toFloat() * outerR),
                strokeWidth = if (major) radius * 0.008f else radius * 0.004f,
            )
        }

        for (mark in 0..LfaMath.SCALE_MAX) {
            val rad = Math.toRadians(LfaMath.needleDegrees(mark * 1000f).toDouble())
            val dot = Offset(c.x + cos(rad).toFloat() * radius * 1.055f, c.y + sin(rad).toFloat() * radius * 1.055f)
            drawCircle(Color.White.copy(alpha = 0.9f * join), radius = radius * 0.010f, center = dot)
        }
    }
}

/** Live Sport rev-band: green through the mid-range, then amber, then bright red toward 8. */
private fun DrawScope.drawSportRevBand(c: Offset, radius: Float, rpm: Float, join: Float) {
    val lit = rpm.coerceIn(0f, LfaMath.RPM_MAX)
    if (lit < 40f) return
    val steps = 48
    val bandR = radius * 0.655f
    val stroke = radius * 0.078f
    for (i in 0 until steps) {
        val a = i * lit / steps
        val b = (i + 1) * lit / steps
        val start = LfaMath.needleDegrees(a)
        val sweep = (LfaMath.needleDegrees(b) - start).coerceAtLeast(0.4f)
        drawArc(
            color = sportBandColor((a + b) * 0.5f).copy(alpha = join),
            startAngle = start,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(c.x - bandR, c.y - bandR),
            size = Size(bandR * 2f, bandR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
    }
}

private fun sportBandColor(rpm: Float): Color {
    val t = (rpm / LfaMath.RPM_MAX).coerceIn(0f, 1f)
    return when {
        t < 0.55f -> SportGreen
        t < 0.72f -> lerpColor(SportGreen, SportAmber, (t - 0.55f) / 0.17f)
        t < 0.82f -> lerpColor(SportAmber, SportRed, (t - 0.72f) / 0.10f)
        else -> SportRed
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val u = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * u,
        green = a.green + (b.green - a.green) * u,
        blue = a.blue + (b.blue - a.blue) * u,
        alpha = 1f,
    )
}

private fun DrawScope.drawRedlineRim(startup: Float, rpm: Float, sport: Boolean) {
    val join = LfaMath.ringJoin(startup)
    if (join <= 0.02f) return
    val c = Offset(size.width / 2f, size.height / 2f)
    val radius = size.minDimension / 2f / 1.06f
    // Red zone sits on the outer rim, 0.90–1.00 R, from 6 to 8.
    val redStart = LfaMath.needleDegrees(LfaMath.REDLINE)
    val redSweep = LfaMath.needleDegrees(LfaMath.RPM_MAX) - redStart
    val rimR = radius * if (sport) 0.978f else 0.945f
    val hot = ((rpm - LfaMath.REDLINE) / 700f).coerceIn(0f, 1f)
    if (hot > 0f) {
        // Soft bloom outside the red zone once the needle enters 6–8.
        drawArc(
            color = RedGlow.copy(alpha = (if (sport) 0.36f else 0.28f) * hot * join),
            startAngle = redStart,
            sweepAngle = redSweep,
            useCenter = false,
            topLeft = Offset(c.x - rimR, c.y - rimR),
            size = Size(rimR * 2f, rimR * 2f),
            style = Stroke(width = radius * 0.16f, cap = StrokeCap.Butt),
        )
    }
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
        style = Stroke(width = radius * ((if (sport) 0.055f else 0.085f) + 0.018f * hot), cap = StrokeCap.Butt),
        alpha = join,
    )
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

/** One tapered blade from the pivot to a point at 0.87 R. Same length at every angle. */
private fun DrawScope.drawNeedle(c: Offset, radius: Float, rpm: Float, alpha: Float) {
    val deg = LfaMath.needleDegrees(rpm)
    val tip = radius * 0.87f
    val hubW = radius * 0.040f
    rotate(deg, c) {
        val blade = Path().apply {
            moveTo(c.x, c.y - hubW / 2f)
            lineTo(c.x + tip, c.y)
            lineTo(c.x, c.y + hubW / 2f)
            close()
        }
        drawPath(blade, NeedleCore.copy(alpha = alpha))
    }
}

private fun DrawScope.drawNumerals(
    radius: Float,
    startup: Float,
    density: Density,
    measurer: TextMeasurer,
    sport: Boolean,
) {
    val numeralR = radius * if (sport) 0.792f else 0.70f
    val fontPx = radius * 0.11f
    val bandLit = LfaMath.ringJoin(startup) > 0.55f
    val style = TextStyle(
        color = if (sport) Color(0xFF14181C) else Color.White,
        fontSize = with(density) { fontPx.toSp() },
        fontStyle = FontStyle.Italic,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.SansSerif,
        shadow = if (sport) null else Shadow(Color(0x991A1F24), Offset(1.2f, 1.2f), 2.2f),
    )
    val cx = size.width / 2f
    val cy = size.height / 2f
    for (i in 0..LfaMath.SCALE_MAX) {
        val reveal = if (bandLit) 1f else LfaMath.dotReveal(startup, i * 5, LfaMath.TICK_COUNT)
        if (reveal <= 0f) continue
        val rad = Math.toRadians(LfaMath.needleDegrees(i * 1000f).toDouble())
        val layout = measurer.measure(i.toString(), style)
        val x = cx + cos(rad).toFloat() * numeralR - layout.size.width / 2f
        val y = cy + sin(rad).toFloat() * numeralR - layout.size.height / 2f
        drawText(layout, topLeft = Offset(x, y), alpha = reveal)
    }
}

/** Opaque readout plates, in dial radii from the centre. Shared with the pixel test. */
internal data class ReadoutPlate(val left: Float, val top: Float, val right: Float, val bottom: Float)

/** Padding drawn around each glyph plate, in dial radii. */
internal const val READOUT_PAD = 0.008f

/**
 * Glyph bounds of the centre readouts, before plate padding.
 * Speed, km/h, the divider, each gear mark, and the odometer are separate plates
 * so the needle can pass behind one readout and reappear in the gap beside it.
 */
internal fun readoutPlates(
    reading: ClusterReading,
    radiusPx: Float,
    density: Density,
    measurer: TextMeasurer,
): List<ReadoutPlate> {
    val speedH = radiusPx * 0.215f
    val speed = measurer.measure(
        reading.speedKmh.roundToInt().toString(),
        TextStyle(
            fontSize = with(density) { (speedH * 1.28f).toSp() },
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.SansSerif,
        ),
    )
    val unit = measurer.measure(
        "km/h",
        TextStyle(fontSize = with(density) { (radiusPx * 0.045f).toSp() }),
    )
    val speedTop = -0.545f
    val speedFont = speedH * 1.28f
    val speedInk = inkBox(speed, speedFont)
    val unitTop = -0.24f
    val unitFont = radiusPx * 0.045f
    val unitInk = inkBox(unit, unitFont)

    val dividerH = with(density) { 1.dp.toPx() }.coerceAtLeast(2f) / radiusPx

    val gear = if (reading.speedKmh < 1f && reading.gear == "P") "P" else reading.gear
    val shown = if (reading.ev) "EV" else gear
    val gearStyle = TextStyle(
        fontSize = with(density) { (radiusPx * 0.16f).toSp() },
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
    )
    val markStyle = TextStyle(fontSize = 13.sp, fontFamily = FontFamily.SansSerif)
    val marks = buildList {
        if (shown != "R") add("R")
        if (shown != "N") add("N")
        add(shown)
        if (shown != "D" && shown != "EV") add("D")
    }
    val gap = with(density) { 8.dp.toPx() }
    val layouts = marks.map { label -> measurer.measure(label, if (label == shown) gearStyle else markStyle) }
    val rowW = layouts.sumOf { it.size.width } + gap * (layouts.size - 1).coerceAtLeast(0)
    val gearH = layouts.maxOf { it.size.height }
    val gearTop = -0.08f
    var markX = -rowW / 2f
    val gearFont = radiusPx * 0.16f
    val markFont = with(density) { 13.sp.toPx() }
    val gearPlates = layouts.mapIndexed { index, layout ->
        val fontPx = if (marks[index] == shown) gearFont else markFont
        val ink = inkBox(layout, fontPx)
        val originY = gearTop + (gearH - layout.size.height) / 2f / radiusPx
        val left = (markX + ink.left) / radiusPx
        val right = (markX + ink.right) / radiusPx
        val top = originY + ink.top / radiusPx
        markX += layout.size.width + gap
        ReadoutPlate(left, top, right, originY + ink.bottom / radiusPx)
    }

    val odo = measurer.measure(
        reading.odometerKm?.let { "${it.roundToInt()} km" } ?: "— km",
        TextStyle(fontSize = with(density) { (radiusPx * 0.042f).toSp() }),
    )
    val odoTop = 0.345f
    val odoInk = inkBox(odo, radiusPx * 0.042f)
    val odoPadX = 0.028f
    val odoPadY = 0.012f

    return buildList {
        add(centeredInk(speed, speedInk, speedTop, radiusPx))
        add(centeredInk(unit, unitInk, unitTop, radiusPx))
        add(ReadoutPlate(-0.14f, -0.145f, 0.14f, -0.145f + dividerH))
        addAll(gearPlates)
        add(
            ReadoutPlate(
                (-odo.size.width / 2f) / radiusPx - odoPadX,
                odoTop + odoInk.top / radiusPx - odoPadY,
                (odo.size.width / 2f) / radiusPx + odoPadX,
                odoTop + odoInk.bottom / radiusPx + odoPadY,
            ),
        )
    }
}

private data class InkBox(val left: Float, val top: Float, val right: Float, val bottom: Float)

/**
 * Visible glyph band. Compose layout boxes and getBoundingBox both span the full
 * line height, which would cover the gaps the needle has to show through.
 */
private fun inkBox(layout: androidx.compose.ui.text.TextLayoutResult, fontPx: Float): InkBox {
    val top = (layout.firstBaseline - fontPx * 0.74f).coerceAtLeast(0f)
    val bottom = (layout.firstBaseline + fontPx * 0.08f).coerceAtMost(layout.size.height.toFloat())
    return InkBox(0f, top, layout.size.width.toFloat(), bottom)
}

private fun centeredInk(
    layout: androidx.compose.ui.text.TextLayoutResult,
    ink: InkBox,
    topFrac: Float,
    radiusPx: Float,
): ReadoutPlate {
    val originX = -layout.size.width / 2f
    return ReadoutPlate(
        (originX + ink.left) / radiusPx,
        topFrac + ink.top / radiusPx,
        (originX + ink.right) / radiusPx,
        topFrac + ink.bottom / radiusPx,
    )
}

private fun DrawScope.drawCenterStack(
    reading: ClusterReading,
    ev: Boolean,
    boxPx: Float,
    diameter: Float,
    startup: Float,
    density: Density,
    measurer: TextMeasurer,
) {
    val radius = diameter / 2f
    val glow = LfaMath.dotReveal(startup, 0).coerceAtLeast(if (startup > 0.02f) 0.4f else 0f)
    val cx = boxPx / 2f
    val cy = boxPx / 2f
    fun yOf(rFrac: Float) = cy + radius * rFrac
    val speedH = radius * 0.215f
    val gear = if (reading.speedKmh < 1f && reading.gear == "P") "P" else reading.gear

    // Opaque plates after the needle. No feather, so the blade stays white up to the plate edge.
    val pad = radius * READOUT_PAD
    fun plate(spec: ReadoutPlate) {
        val left = cx + spec.left * radius - pad
        val top = cy + spec.top * radius - pad
        val width = (spec.right - spec.left) * radius + pad * 2f
        val height = (spec.bottom - spec.top) * radius + pad * 2f
        val corner = CornerRadius(radius * 0.02f, radius * 0.02f)
        drawRoundRect(Color.Black, Offset(left, top), Size(width, height), corner)
    }
    readoutPlates(reading, radius, density, measurer).forEach { plate(it) }

    fun paint(text: String, style: TextStyle, top: Float, xShift: Float = 0f) {
        val layout = measurer.measure(text, style)
        val origin = Offset(cx - layout.size.width / 2f + xShift, top)
        drawText(layout, topLeft = origin, alpha = glow)
    }

    paint(
        reading.speedKmh.roundToInt().toString(),
        TextStyle(
            color = Color.White,
            fontSize = with(density) { (speedH * 1.28f).toSp() },
            fontWeight = FontWeight.Light,
            fontFamily = FontFamily.SansSerif,
        ),
        yOf(-0.545f),
    )
    paint(
        "km/h",
        TextStyle(color = Muted, fontSize = with(density) { (radius * 0.045f).toSp() }),
        yOf(-0.24f),
    )
    val dividerW = radius * 0.28f
    val dividerH = with(density) { 1.dp.toPx() }.coerceAtLeast(2f)
    val dividerTop = yOf(-0.145f)
    drawRect(
        Color(0xFF8E98A2).copy(alpha = glow),
        Offset(cx - dividerW / 2f, dividerTop),
        Size(dividerW, dividerH),
    )

    val shown = if (ev) "EV" else gear
    val gearStyle = TextStyle(
        color = if (ev) Color(0xFF9DFFD0) else Color.White,
        fontSize = with(density) { (radius * 0.16f).toSp() },
        fontWeight = FontWeight.Medium,
        fontFamily = FontFamily.SansSerif,
    )
    val markStyle = TextStyle(color = Muted, fontSize = 13.sp, fontFamily = FontFamily.SansSerif)
    val marks = buildList {
        if (shown != "R") add("R")
        if (shown != "N") add("N")
        add(shown)
        if (shown != "D" && shown != "EV") add("D")
    }
    val gap = with(density) { 8.dp.toPx() }
    val layouts = marks.map { label ->
        measurer.measure(label, if (label == shown) gearStyle else markStyle)
    }
    val rowW = layouts.sumOf { it.size.width } + gap * (layouts.size - 1).coerceAtLeast(0)
    var x = cx - rowW / 2f
    val gearTop = yOf(-0.08f)
    val gearH = layouts.maxOf { it.size.height }
    layouts.forEachIndexed { index, layout ->
        val top = gearTop + (gearH - layout.size.height) / 2f
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(x, top),
            alpha = glow,
        )
        x += layout.size.width + gap
    }

    if (ev) {
        val meterW = radius * 0.42f
        val meterH = radius * 0.06f
        val meterTop = yOf(0.22f)
        val stroke = meterH * 0.42f
        val y = meterTop + meterH * 0.55f
        val left = cx - meterW / 2f
        drawLine(Color(0xFF3DDC97), Offset(left + meterW * 0.04f, y), Offset(left + meterW * 0.34f, y), stroke, StrokeCap.Butt)
        drawLine(Cyan, Offset(left + meterW * 0.36f, y), Offset(left + meterW * 0.64f, y), stroke, StrokeCap.Butt)
        drawLine(Amber, Offset(left + meterW * 0.66f, y), Offset(left + meterW * 0.96f, y), stroke, StrokeCap.Butt)
        val t = ((LfaMath.powerFraction(reading.packKw) + 1f) * 0.5f).coerceIn(0f, 1f)
        drawCircle(Color.White, radius = meterH * 0.28f, center = Offset(left + meterW * t, y))
    }
    val odoText = reading.odometerKm?.let { "${it.roundToInt()} km" } ?: "— km"
    val odoStyle = TextStyle(color = Color.White, fontSize = with(density) { (radius * 0.042f).toSp() })
    val odoLayout = measurer.measure(odoText, odoStyle)
    val odoTop = yOf(0.345f)
    val scrimPadX = radius * 0.028f
    val scrimPadY = radius * 0.012f
    drawRoundRect(
        Color.Black.copy(alpha = 0.88f * glow),
        Offset(cx - odoLayout.size.width / 2f - scrimPadX, odoTop - scrimPadY),
        Size(odoLayout.size.width + scrimPadX * 2f, odoLayout.size.height + scrimPadY * 2f),
        CornerRadius(radius * 0.018f, radius * 0.018f),
    )
    paint(odoText, odoStyle, odoTop)
    paint(
        "×1000 RPM",
        TextStyle(
            color = Color(0xFF8E98A2),
            fontSize = with(density) { (radius * 0.032f).toSp() },
            fontStyle = FontStyle.Italic,
        ),
        yOf(0.90f),
    )
    // Drive-mode pill sits on top of the needle, centered under R N D.
    val hubW = radius * 0.28f
    val hubH = radius * 0.08f
    val hubTop = yOf(0.12f)
    drawRoundRect(
        Color.White.copy(alpha = glow),
        Offset(cx - hubW / 2f, hubTop),
        Size(hubW, hubH),
        CornerRadius(hubH / 2f, hubH / 2f),
    )
    val mode = driveModeLabel(reading)
    val modeLayout = measurer.measure(
        mode,
        TextStyle(
            color = Color(0xFF14181C),
            fontSize = with(density) { (radius * 0.034f).toSp() },
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
        ),
    )
    drawText(
        textLayoutResult = modeLayout,
        topLeft = Offset(cx - modeLayout.size.width / 2f, hubTop + (hubH - modeLayout.size.height) / 2f),
        alpha = glow,
    )
}

/** Live hybrid badge: EV, CHG, ECO, NORMAL, or PWR. */
internal fun driveModeLabel(reading: ClusterReading): String {
    val kw = reading.packKw ?: 0f
    if (kw <= -1f) return "CHG"
    if (reading.ev) return "EV"
    if (reading.rpm >= LfaMath.REDLINE || kw >= 20f) return "PWR"
    if (reading.speedKmh < 8f && reading.rpm < 1_600f) return "ECO"
    return "NORMAL"
}

/**
 * Landscape menu centre. Right-side gauges hide as the ring slides, and the
 * coolant/fuel arcs keep a clear gap from the menu panel.
 */
internal fun landscapeMenuCenterX(width: Float, radius: Float, density: Density): Float {
    val panel = width * 0.48f
    val gap = with(density) { 28.dp.toPx() }
    val minX = panel + gap + landscapeLeftGaugeExtent(radius, density)
    val maxX = width - radius * 1.08f - with(density) { 8.dp.toPx() }
    return ((minX + maxX) / 2f).coerceIn(minX, maxX.coerceAtLeast(minX))
}

private fun landscapeLeftGaugeExtent(radius: Float, density: Density): Float {
    val gaugeR = radius * GAUGE_R
    val arcOuter = gaugeR + gaugeR * 0.055f
    val coolantR = labelRadius(radius, density, 228f, "COOLANT", "89°C")
    val fuelR = labelRadius(radius, density, 130f, "FUEL", "62%")
    val coolantHalfW = with(density) { 11.sp.toPx() } * 3.4f
    val fuelHalfW = with(density) { 11.sp.toPx() } * 1.8f
    val coolantLeft = -cos(Math.toRadians(228.0)).toFloat() * coolantR + coolantHalfW
    val fuelLeft = -cos(Math.toRadians(150.0)).toFloat() * arcOuter
    val coolantArcLeft = -cos(Math.toRadians(198.0)).toFloat() * arcOuter
    return maxOf(coolantLeft, fuelLeft, coolantArcLeft, -cos(Math.toRadians(130.0)).toFloat() * fuelR + fuelHalfW)
}

/** Label centre radius that leaves a clear gap outside the arc ticks. */
private fun labelRadius(radius: Float, density: Density, deg: Float, caption: String, value: String): Float {
    val gaugeR = radius * GAUGE_R
    val arcOuter = gaugeR + gaugeR * 0.055f
    val clearance = with(density) { 12.dp.toPx() }
    val capPx = with(density) { 11.sp.toPx() }
    val valPx = with(density) { 14.sp.toPx() }
    val halfH = (capPx + valPx) * 0.78f
    val halfW = maxOf(caption.length, value.length) * capPx * 0.42f
    val rad = Math.toRadians(deg.toDouble())
    val radialHalf = abs(cos(rad).toFloat()) * halfW + abs(sin(rad).toFloat()) * halfH
    return arcOuter + clearance + radialHalf
}

@Composable
private fun SideGauges(
    reading: ClusterReading,
    centerX: Float,
    centerY: Float,
    radius: Float,
    alpha: Float,
    slide: Float,
    modifier: Modifier,
) {
    val density = LocalDensity.current
    val gaugeR = radius * GAUGE_R
    val coolant = reading.coolantC ?: 0f
    val fuel = reading.fuelPct ?: 0f
    val soc = reading.soc ?: 0f
    val volts = reading.volts ?: 0f
    // Landscape menu: right-hand gauges fade out before the ring covers them.
    val rightAlpha = alpha * (1f - (slide / 0.42f).coerceIn(0f, 1f))
    val coolantValue = reading.coolantC?.let { "${it.roundToInt()}°C" } ?: "—"
    val fuelValue = reading.fuelPct?.let { "${it.roundToInt()}%" } ?: "—"
    val socValue = reading.soc?.let { "${it.roundToInt()}%" } ?: "—"
    val voltValue = reading.volts?.let { "%.1fV".format(it) } ?: "—"
    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            drawHousing(centerX, centerY, gaugeR, 198f, 64f, alpha)
            drawHousing(centerX, centerY, gaugeR, 98f, 64f, alpha)
            drawSideArc(centerX, centerY, gaugeR, 200f, 56f, ((coolant - 40f) / 80f), alpha, hot = true)
            drawSideArc(centerX, centerY, gaugeR, 104f, 52f, fuel / 100f, alpha, hot = false)
            drawTicks(centerX, centerY, gaugeR, 200f, 56f, alpha)
            drawTicks(centerX, centerY, gaugeR, 104f, 52f, alpha)
            drawIcon(centerX, centerY, radius * 1.20f, 228f, alpha, IconKind.COOLANT)
            drawIcon(centerX, centerY, radius * 1.20f, 130f, alpha, IconKind.FUEL)
            if (rightAlpha > 0.02f) {
                drawHousing(centerX, centerY, gaugeR, 278f, 64f, rightAlpha)
                drawHousing(centerX, centerY, gaugeR, 18f, 64f, rightAlpha)
                drawSideArc(centerX, centerY, gaugeR, 284f, 56f, soc / 100f, rightAlpha, hot = false, fromEnd = true)
                drawSideArc(centerX, centerY, gaugeR, 24f, 52f, ((volts - 11f) / 4f), rightAlpha, hot = false, fromEnd = true, warn = volts < 12.1f)
                drawTicks(centerX, centerY, gaugeR, 284f, 56f, rightAlpha)
                drawTicks(centerX, centerY, gaugeR, 24f, 52f, rightAlpha)
                drawIcon(centerX, centerY, radius * 1.20f, 312f, rightAlpha, IconKind.SOC)
                drawIcon(centerX, centerY, radius * 1.20f, 50f, rightAlpha, IconKind.VOLT)
            }
            drawWarningLamps(centerX, centerY, radius, gaugeR, reading, alpha)
        }
        GaugeCaption("COOLANT", coolantValue, centerX, centerY, labelRadius(radius, density, 228f, "COOLANT", coolantValue), 228f, density, alpha)
        GaugeCaption("FUEL", fuelValue, centerX, centerY, labelRadius(radius, density, 130f, "FUEL", fuelValue), 130f, density, alpha)
        GapReadout(leftGapStatus(reading), centerX, centerY, radius * 1.16f, 180f, density, alpha)
        if (rightAlpha > 0.02f) {
            GaugeCaption("HV BATT", socValue, centerX, centerY, labelRadius(radius, density, 312f, "HV BATT", socValue), 312f, density, rightAlpha)
            GaugeCaption("12V BATT", voltValue, centerX, centerY, labelRadius(radius, density, 50f, "12V BATT", voltValue), 50f, density, rightAlpha)
            GapReadout(reading.clock, centerX, centerY, radius * 1.16f, 0f, density, rightAlpha)
        }
    }
}

private fun leftGapStatus(reading: ClusterReading): String {
    if (reading.ev) return "EV"
    val outside = reading.outsideC?.let { "${it.roundToInt()}°C" }
    return outside ?: "HYBRID"
}

private enum class IconKind { COOLANT, FUEL, SOC, VOLT }

private fun DrawScope.drawHousing(cx: Float, cy: Float, radius: Float, start: Float, sweep: Float, alpha: Float) {
    drawArc(
        Color(0xFF141A22).copy(alpha = 0.92f * alpha),
        start,
        sweep,
        false,
        Offset(cx - radius, cy - radius),
        Size(radius * 2f, radius * 2f),
        style = Stroke(radius * 0.062f, cap = StrokeCap.Round),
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
    val bar = radius * 0.022f
    drawArc(Color(0xFF2A3540).copy(alpha = alpha), start, sweep, false, topLeft, arcSize, style = Stroke(bar))
    val filled = fraction.coerceIn(0f, 1f)
    val segments = 11
    val gap = 1.15f
    val usable = sweep - gap * (segments - 1)
    val seg = usable / segments
    val lit = (segments * filled).toInt().coerceIn(0, segments)
    val fillTint = if (warn) Amber else Ice
    for (i in 0 until lit) {
        val index = if (fromEnd) segments - 1 - i else i
        val segStart = start + index * (seg + gap)
        drawArc(fillTint.copy(alpha = alpha), segStart, seg, false, topLeft, arcSize, style = Stroke(bar, cap = StrokeCap.Butt))
    }
    val tipStart = if (fromEnd) start else start + sweep * 0.88f
    drawArc(
        (if (hot || warn) SportRed else RedDeep).copy(alpha = 0.95f * alpha),
        tipStart,
        sweep * 0.12f,
        false,
        topLeft,
        arcSize,
        style = Stroke(bar * 0.85f, cap = StrokeCap.Butt),
    )
}

private fun DrawScope.drawTicks(cx: Float, cy: Float, radius: Float, start: Float, sweep: Float, alpha: Float) {
    for (i in 0..8) {
        val deg = start + sweep * i / 8f
        val rad = Math.toRadians(deg.toDouble())
        val inner = radius + radius * 0.028f
        val outer = radius + radius * if (i % 2 == 0) 0.062f else 0.048f
        val tip = i == 0 || i == 8
        drawLine(
            (if (tip) SportRed else Color.White).copy(alpha = (if (tip) 0.92f else 0.78f) * alpha),
            Offset(cx + cos(rad).toFloat() * inner, cy + sin(rad).toFloat() * inner),
            Offset(cx + cos(rad).toFloat() * outer, cy + sin(rad).toFloat() * outer),
            strokeWidth = radius * 0.0065f,
        )
    }
}

private fun DrawScope.drawWarningLamps(
    cx: Float,
    cy: Float,
    radius: Float,
    gaugeR: Float,
    reading: ClusterReading,
    alpha: Float,
) {
    val batteryOn = reading.warnBattery || (reading.volts != null && reading.volts < 12.1f)
    val engineOn = reading.warnCheckEngine
    val coolantOn = reading.warnCoolant || (reading.coolantC != null && reading.coolantC >= 105f)
    // Sit under the Fuel caption, clear of the 62% value and the arc ticks.
    val rowY = cy + radius * 1.58f
    val rowX = cx - radius * 1.18f
    val gap = radius * 0.15f
    val lamp = radius * 0.072f
    drawWarnLamp(Offset(rowX - gap, rowY), lamp, batteryOn, Amber, alpha, WarnLamp.BATTERY)
    drawWarnLamp(Offset(rowX, rowY), lamp, engineOn, Amber, alpha, WarnLamp.ENGINE)
    drawWarnLamp(Offset(rowX + gap, rowY), lamp, coolantOn, SportRed, alpha, WarnLamp.COOLANT)
}

private enum class WarnLamp { BATTERY, ENGINE, COOLANT }

private fun DrawScope.drawWarnLamp(p: Offset, s: Float, lit: Boolean, hot: Color, alpha: Float, kind: WarnLamp) {
    val tint = (if (lit) hot else Color(0xFF8A949E)).copy(alpha = (if (lit) 1f else 0.55f) * alpha)
    val stroke = Stroke(width = s * 0.18f, cap = StrokeCap.Round)
    when (kind) {
        WarnLamp.BATTERY -> {
            drawRoundRect(tint, Offset(p.x - s * 0.70f, p.y - s * 0.38f), Size(s * 1.20f, s * 0.76f), CornerRadius(s * 0.10f), style = stroke)
            drawRect(tint, Offset(p.x + s * 0.50f, p.y - s * 0.16f), Size(s * 0.16f, s * 0.32f))
        }
        WarnLamp.ENGINE -> {
            drawRoundRect(tint, Offset(p.x - s * 0.62f, p.y - s * 0.22f), Size(s * 1.24f, s * 0.58f), CornerRadius(s * 0.08f), style = stroke)
            drawLine(tint, Offset(p.x - s * 0.28f, p.y - s * 0.22f), Offset(p.x - s * 0.28f, p.y - s * 0.52f), strokeWidth = s * 0.14f, cap = StrokeCap.Round)
            drawLine(tint, Offset(p.x + s * 0.28f, p.y - s * 0.22f), Offset(p.x + s * 0.28f, p.y - s * 0.52f), strokeWidth = s * 0.14f, cap = StrokeCap.Round)
            drawLine(tint, Offset(p.x - s * 0.86f, p.y + s * 0.06f), Offset(p.x - s * 0.62f, p.y + s * 0.06f), strokeWidth = s * 0.14f, cap = StrokeCap.Round)
        }
        WarnLamp.COOLANT -> {
            drawLine(tint, Offset(p.x, p.y - s * 0.62f), Offset(p.x, p.y + s * 0.08f), strokeWidth = s * 0.16f, cap = StrokeCap.Round)
            drawCircle(tint, radius = s * 0.28f, center = Offset(p.x, p.y + s * 0.32f), style = stroke)
        }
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
private fun GapReadout(
    text: String,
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
    Text(
        text,
        color = Silver,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.graphicsLayer {
            translationX = x - size.width / 2f
            translationY = y - size.height / 2f
            this.alpha = alpha
        },
    )
}

@Composable
private fun PortraitInfo(reading: ClusterReading, modifier: Modifier) {
    val active = reading.alerts.filter { it.severity != "OK" }
    BoxWithConstraints(modifier) {
        val gap = 8.dp
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
            Text("HYBRID FLOW", color = Muted, fontSize = 13.sp, letterSpacing = 1.sp)
            PowerFlowStrip(reading, compact = true)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoCard("TRIP", "${reading.tripKm?.let { "%.1f".format(it) } ?: "—"} km", "EV ${reading.evShare?.roundToInt() ?: "—"}%", Modifier.weight(1f), compact = true)
                InfoCard("FUEL", "${reading.consumption?.let { "%.1f".format(it) } ?: "—"} L/100", reading.fuelRate?.let { "%.1f L/h".format(it) } ?: "—", Modifier.weight(1f), compact = true)
                InfoCard("HV BATT", "${reading.soc?.let { "%.0f".format(it) } ?: "—"}%", "Δ ${reading.blockDelta?.let { "%.2f".format(it) } ?: "—"} V", Modifier.weight(1f), compact = true)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoCard("COOLANT", reading.coolantC?.let { "${it.roundToInt()} °C" } ?: "—", "Engine", Modifier.weight(1f), compact = true, extraBottom = 6.dp)
                InfoCard("12 V", reading.volts?.let { "%.2f V".format(it) } ?: "—", "Aux battery", Modifier.weight(1f), compact = true, extraBottom = 6.dp)
                InfoCard("INVERTER", reading.inverterC?.let { "${it.roundToInt()} °C" } ?: "—", "Power control", Modifier.weight(1f), compact = true, extraBottom = 6.dp)
                InfoCard("HV TEMP", reading.hvTempC?.let { "${it.roundToInt()} °C" } ?: "—", "Pack", Modifier.weight(1f), compact = true, extraBottom = 6.dp)
            }
            Column(
                Modifier.fillMaxWidth().background(Color(0xFF10161C)).padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("ALERTS", color = Muted, fontSize = 12.sp, letterSpacing = 1.sp)
                if (active.isEmpty()) {
                    Text("No active alerts", color = Silver, fontSize = 16.sp)
                } else {
                    active.take(2).forEach { alert ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(alert.severity, color = alertColor(alert.severity), fontSize = 14.sp, modifier = Modifier.width(56.dp), maxLines = 1)
                            Column(Modifier.weight(1f)) {
                                Text(keepUnits(alert.title), color = Color.White, fontSize = 15.sp, maxLines = 1)
                                Text(keepUnits(alert.detail), color = Muted, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PowerFlowStrip(reading: ClusterReading, compact: Boolean = false) {
    val flowing = (reading.packKw ?: 0f) != 0f || reading.rpm > 400f || reading.speedKmh > 1f
    val pulse = rememberInfiniteTransition(label = "flow")
    val phase by pulse.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "flow-phase",
    )
    val nodes = listOf(
        FlowNode("ENG", if (reading.ev) "OFF" else "${reading.rpm.roundToInt()} r/min", FlowIcon.ENGINE, !reading.ev && reading.rpm > 400f),
        FlowNode("MG1", reading.mg1Rpm?.let { "${it.roundToInt()} r/min" } ?: "—", FlowIcon.MG, (reading.mg1Rpm ?: 0f) > 50f),
        FlowNode("BATT", reading.packKw?.let { "%.1f kW".format(it) } ?: "—", FlowIcon.BATTERY, (reading.packKw ?: 0f) != 0f),
        FlowNode("MG2", reading.mg2Rpm?.let { "${it.roundToInt()} r/min" } ?: "—", FlowIcon.MG, (reading.mg2Rpm ?: 0f) > 50f),
        FlowNode("WHL", "${reading.speedKmh.roundToInt()} km/h", FlowIcon.WHEEL, reading.speedKmh > 1f),
    )
    Canvas(Modifier.fillMaxWidth().height(if (compact) 70.dp else 112.dp)) {
        val n = nodes.size
        val slot = size.width / n
        val cy = size.height * 0.46f
        val nodeR = size.height * 0.30f
        for (i in 0 until n - 1) {
            val x0 = slot * i + slot / 2f + nodeR
            val x1 = slot * (i + 1) + slot / 2f - nodeR
            val live = flowing && (nodes[i].live || nodes[i + 1].live)
            val base = if (live) Color(0xFFF2F8FA) else Color(0xFF243038)
            if (live) {
                drawLine(Color(0xFF8FD4FF).copy(alpha = 0.55f), Offset(x0, cy), Offset(x1, cy), strokeWidth = 16f, cap = StrokeCap.Round)
            }
            drawLine(base.copy(alpha = if (live) 1f else 0.45f), Offset(x0, cy), Offset(x1, cy), strokeWidth = if (live) 8f else 2.5f, cap = StrokeCap.Round)
            if (live) {
                val travel = x0 + (x1 - x0) * phase
                drawCircle(Color.White, radius = 7f, center = Offset(travel, cy))
            }
        }
        nodes.forEachIndexed { i, node ->
            val x = slot * i + slot / 2f
            drawCircle(Color(0xFF1A222C), radius = nodeR, center = Offset(x, cy))
            drawCircle(if (node.live) Color(0xFFD5E4EE) else Color(0xFF6E7C88), radius = nodeR, center = Offset(x, cy), style = Stroke(width = 3f))
            drawFlowIcon(node.icon, Offset(x, cy), nodeR * 0.92f, if (node.live) Color(0xFFF4F7FA) else Color(0xFFAEB6BE))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        nodes.forEach { node ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(node.label, color = Muted, fontSize = 12.sp)
                Text(node.value, color = Color.White, fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

private enum class FlowIcon { ENGINE, MG, BATTERY, WHEEL }

private data class FlowNode(val label: String, val value: String, val icon: FlowIcon, val live: Boolean)

private fun DrawScope.drawFlowIcon(icon: FlowIcon, center: Offset, size: Float, tint: Color) {
    val stroke = Stroke(width = size * 0.10f, cap = StrokeCap.Round)
    when (icon) {
        FlowIcon.ENGINE -> {
            drawRoundRect(tint, Offset(center.x - size * 0.34f, center.y - size * 0.10f), Size(size * 0.68f, size * 0.34f), CornerRadius(size * 0.05f), style = stroke)
            drawLine(tint, Offset(center.x - size * 0.16f, center.y - size * 0.10f), Offset(center.x - size * 0.16f, center.y - size * 0.30f), strokeWidth = size * 0.09f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x + size * 0.16f, center.y - size * 0.10f), Offset(center.x + size * 0.16f, center.y - size * 0.30f), strokeWidth = size * 0.09f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x - size * 0.46f, center.y + size * 0.06f), Offset(center.x - size * 0.34f, center.y + size * 0.06f), strokeWidth = size * 0.09f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x + size * 0.34f, center.y + size * 0.06f), Offset(center.x + size * 0.46f, center.y + size * 0.06f), strokeWidth = size * 0.09f, cap = StrokeCap.Round)
        }
        FlowIcon.MG -> {
            drawCircle(tint, radius = size * 0.30f, center = center, style = stroke)
            drawLine(tint, Offset(center.x - size * 0.12f, center.y + size * 0.12f), Offset(center.x - size * 0.12f, center.y - size * 0.12f), strokeWidth = size * 0.08f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x - size * 0.12f, center.y - size * 0.12f), Offset(center.x, center.y + size * 0.04f), strokeWidth = size * 0.08f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x, center.y + size * 0.04f), Offset(center.x + size * 0.12f, center.y - size * 0.12f), strokeWidth = size * 0.08f, cap = StrokeCap.Round)
            drawLine(tint, Offset(center.x + size * 0.12f, center.y - size * 0.12f), Offset(center.x + size * 0.12f, center.y + size * 0.12f), strokeWidth = size * 0.08f, cap = StrokeCap.Round)
        }
        FlowIcon.BATTERY -> {
            drawRoundRect(tint, Offset(center.x - size * 0.30f, center.y - size * 0.16f), Size(size * 0.52f, size * 0.34f), CornerRadius(size * 0.04f), style = stroke)
            drawRect(tint, Offset(center.x + size * 0.22f, center.y - size * 0.07f), Size(size * 0.08f, size * 0.14f))
            drawLine(tint, Offset(center.x - size * 0.16f, center.y), Offset(center.x - size * 0.04f, center.y), strokeWidth = size * 0.07f)
            drawLine(tint, Offset(center.x - size * 0.10f, center.y - size * 0.07f), Offset(center.x - size * 0.10f, center.y + size * 0.07f), strokeWidth = size * 0.07f)
            drawLine(tint, Offset(center.x + size * 0.04f, center.y), Offset(center.x + size * 0.14f, center.y), strokeWidth = size * 0.07f)
        }
        FlowIcon.WHEEL -> {
            drawCircle(tint, radius = size * 0.32f, center = center, style = stroke)
            drawCircle(tint, radius = size * 0.08f, center = center)
            drawLine(tint, Offset(center.x, center.y - size * 0.28f), Offset(center.x, center.y + size * 0.28f), strokeWidth = size * 0.06f)
            drawLine(tint, Offset(center.x - size * 0.28f, center.y), Offset(center.x + size * 0.28f, center.y), strokeWidth = size * 0.06f)
        }
    }
}

private fun alertColor(severity: String): Color = when (severity) {
    "HIGH" -> Color(0xFFE0A090)
    "WATCH" -> Amber
    else -> Muted
}

@Composable
private fun InfoCard(
    title: String,
    value: String,
    detail: String,
    modifier: Modifier,
    compact: Boolean = false,
    extraBottom: androidx.compose.ui.unit.Dp = 0.dp,
) {
    val padTop = if (compact) 8.dp else 10.dp
    val padBottom = (if (compact) 8.dp else 10.dp) + extraBottom
    Column(
        modifier.background(Color(0xFF10161C)).padding(
            start = 10.dp,
            end = 10.dp,
            top = padTop,
            bottom = padBottom,
        ),
    ) {
        Text(title, color = Muted, fontSize = 12.sp, maxLines = 1)
        Text(value, color = Color.White, fontSize = if (compact) 18.sp else 22.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(detail, color = Caption, fontSize = 13.sp, maxLines = 1)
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
    onSport: ((Boolean) -> Unit)?,
    sport: Boolean,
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
                Box(Modifier.width(188.dp).fillMaxHeight()) { list() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    MenuBody(reading, menu, onClassic, onSport, sport)
                }
            }
        } else {
            Row(Modifier.fillMaxSize().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.width(168.dp).fillMaxHeight()) { list() }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    MenuBody(reading, menu, onClassic, onSport, sport)
                }
            }
        }
    }
}

@Composable
private fun MenuBody(
    reading: ClusterReading,
    menu: ClusterMenu,
    onClassic: (() -> Unit)?,
    onSport: ((Boolean) -> Unit)?,
    sport: Boolean,
) {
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
                if (reading.blocks.isEmpty()) {
                    Text("Waiting for HV block data", color = Muted, fontSize = 15.sp)
                } else {
                    BlockStrip(reading.blocks)
                }
            }
            ClusterMenu.AUDIO -> {
                Info("STAGE", "Stage 1 · head unit")
                Info("TARGET", "Rock / metal")
                RtaMini(reading)
                Info("ADVICE", reading.audioAdvice)
            }
            ClusterMenu.ALERTS -> {
                val active = reading.alerts.filter { it.severity != "OK" }
                if (active.isEmpty()) {
                    Text("No active alerts", color = Silver, fontSize = 16.sp)
                } else {
                    active.forEach { alert ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(alert.severity, color = alertColor(alert.severity), fontSize = 15.sp, modifier = Modifier.width(58.dp), maxLines = 1)
                            Column(Modifier.weight(1f)) {
                                Text(keepUnits(alert.title), color = Color.White, fontSize = 16.sp, maxLines = 2)
                                Text(keepUnits(alert.detail), color = Muted, fontSize = 14.sp, maxLines = 1)
                            }
                        }
                    }
                }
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
                Info("SCALE", "0–8 ×1000")
                Info("REDLINE", "6,000")
                FaceChoice("Normal", selected = !sport, enabled = onSport != null) { onSport?.invoke(false) }
                FaceChoice("Sport", selected = sport, enabled = onSport != null) { onSport?.invoke(true) }
                if (onClassic != null) {
                    Text(
                        "Switch to classic UI",
                        color = MenuHi,
                        fontSize = 16.sp,
                        modifier = Modifier.clickable(onClick = onClassic).padding(top = 8.dp).heightIn(min = 56.dp),
                    )
                }
                // Leave room so the engine-sound overlay does not cover the face and classic-UI controls.
                Spacer(Modifier.height(220.dp))
            }
        }
    }
}

@Composable
private fun FaceChoice(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) MenuHi else Color(0xFF12181F))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (selected) Color(0xFF101820) else Color.White,
            fontSize = 16.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun Info(label: String, value: String) {
    val measurer = rememberTextMeasurer(cacheSize = 32)
    val density = LocalDensity.current
    val labelStyle = TextStyle(color = Muted, fontSize = 15.sp)
    val valueStyle = TextStyle(color = Color.White, fontSize = 16.sp)
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        val gapPx = with(density) { 16.dp.toPx() }
        val labelW = measurer.measure(label, labelStyle, maxLines = 1).size.width
        val valueW = measurer.measure(value, valueStyle, maxLines = 1, softWrap = false).size.width
        val fits = labelW + gapPx + valueW <= constraints.maxWidth
        if (!fits) {
            Column(Modifier.fillMaxWidth()) {
                Text(label, color = Muted, fontSize = 14.sp, maxLines = 1)
                Text(value, color = Color.White, fontSize = 16.sp, maxLines = 1, softWrap = false)
            }
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, color = Muted, fontSize = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
                Text(
                    value,
                    color = Color.White,
                    fontSize = 16.sp,
                    maxLines = 1,
                    softWrap = false,
                    textAlign = TextAlign.End,
                )
            }
        }
    }
}

@Composable
private fun BlockStrip(blocks: List<Float>) {
    Canvas(Modifier.fillMaxWidth().height(34.dp)) {
        if (blocks.isEmpty()) return@Canvas
        val minV = blocks.min()
        val maxV = blocks.max()
        val lo = minV - 0.1f
        val hi = maxOf(maxV + 0.1f, lo + 0.4f)
        val span = (hi - lo).coerceAtLeast(0.4f)
        val barW = size.width / blocks.size
        val barWidth = (barW - 2f).coerceAtLeast(1f)
        blocks.forEachIndexed { index, v ->
            val bh = ((v - lo) / span * size.height).coerceIn(4f, size.height)
            drawRect(
                if (v == minV || v == maxV) Amber else Cyan,
                Offset(index * barW + 1f, size.height - bh),
                Size(barWidth, bh),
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
        if (reading.rtaDb.isEmpty()) return@Canvas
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

private fun fmt(v: Float?) = v?.let { "%.2f".format(it) } ?: "—"

private fun keepUnits(text: String): String = text
    .replace(" °C", "\u00A0°C")
    .replace(" V", "\u00A0V")
    .replace(" %", "\u00A0%")
