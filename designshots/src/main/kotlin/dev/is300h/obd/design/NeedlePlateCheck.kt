package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.READOUT_PAD
import dev.is300h.obd.lfa.readoutPlates
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.system.exitProcess

/**
 * Readout pixels must stay intact, and the needle blade must be present just
 * outside the hub unless an opaque readout plate covers that sample.
 */
fun main() {
    val width = 3168
    val height = 1440
    val density = 3.1875f
    val diameter = height * 0.57f
    val radius = diameter / 2f
    val restX = width * 0.50f
    val cy = height * 0.48f
    val measurer = TextMeasurer(createFontFamilyResolver(), Density(density), LayoutDirection.Ltr)
    val failures = mutableListOf<String>()

    val sweep = ClusterReading(rpm = 0f, speedKmh = 64f, gear = "D", packKw = 12f, connected = false)
    val sweepFrames = (0..8).map { step ->
        val rpm = step * 1000f
        rpm to render(width, height, density, sweep.copy(rpm = rpm), ClusterPose(needleRpm = rpm))
    }
    failures += plateFailures("sweep", sweepFrames, sweep, width, restX, cy, radius, density, measurer)
    for ((rpm, pixels) in sweepFrames) {
        failures += axisFailures("sweep $rpm", pixels, width, height, restX, cy, radius, rpm, sweep, density, measurer)
    }

    val cases = listOf(
        ReviewCase("idle", ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f, connected = false), ClusterPose(), restX),
        ReviewCase("mid", ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f, connected = false), ClusterPose(), restX),
        ReviewCase("redline", ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f, connected = false), ClusterPose(), restX),
        ReviewCase(
            "hybrid",
            ClusterReading(rpm = 5570f, speedKmh = 57f, gear = "D", packKw = 10.8f, connected = false),
            ClusterPose(slide = 1f, menu = ClusterMenu.HYBRID, previousMenu = ClusterMenu.DASHBOARD),
            menuCenterX(width, radius, density),
        ),
    )
    for (case in cases) {
        val pixels = render(width, height, density, case.reading, case.pose)
        val otherRpm = if (case.reading.rpm < 4000f) case.reading.rpm + 1800f else case.reading.rpm - 1800f
        val other = render(width, height, density, case.reading.copy(rpm = otherRpm), case.pose.copy(needleRpm = otherRpm))
        failures += plateFailures(
            case.name,
            listOf(case.reading.rpm to pixels, otherRpm to other),
            case.reading,
            width,
            case.cx,
            cy,
            radius,
            density,
            measurer,
        )
        failures += axisFailures(case.name, pixels, width, height, case.cx, cy, radius, case.reading.rpm, case.reading, density, measurer)
        failures += hubBandFailures(case.name, pixels, width, height, case.cx, cy, radius, case.reading.rpm, case.reading, density, measurer)
    }

    if (failures.isNotEmpty()) {
        failures.forEach { println("FAIL $it") }
        exitProcess(1)
    }
    println("needle plate check passed")
}

private data class ReviewCase(
    val name: String,
    val reading: ClusterReading,
    val pose: ClusterPose,
    val cx: Float,
)

private fun menuCenterX(width: Int, radius: Float, density: Float): Float {
    val panel = width * 0.48f
    val gaugeExtent = radius * 1.48f
    val margin = 8f * density
    val minX = panel + radius * 1.02f
    val maxX = width - gaugeExtent - margin
    return ((minX + maxX) / 2f).coerceIn(minX, maxX.coerceAtLeast(minX))
}

private fun plateFailures(
    label: String,
    frames: List<Pair<Float, IntArray>>,
    reading: ClusterReading,
    width: Int,
    cx: Float,
    cy: Float,
    radius: Float,
    density: Float,
    measurer: TextMeasurer,
): List<String> {
    val plates = readoutPlates(reading, radius, Density(density), measurer)
    val reference = frames.first().second
    val failures = mutableListOf<String>()
    for ((rpm, pixels) in frames) {
        var changed = 0
        for (plate in plates) {
            val left = (cx + plate.left * radius).roundToInt() + 2
            val right = (cx + plate.right * radius).roundToInt() - 2
            val top = (cy + plate.top * radius).roundToInt() + 2
            val bottom = (cy + plate.bottom * radius).roundToInt() - 2
            if (right <= left || bottom <= top) continue
            for (y in top..bottom) {
                for (x in left..right) {
                    if (x !in 0 until width) continue
                    if (pixels[y * width + x] != reference[y * width + x]) changed++
                }
            }
        }
        if (changed > 0) failures += "$label rpm $rpm changed $changed readout-plate pixels"
    }
    return failures
}

private fun axisFailures(
    label: String,
    pixels: IntArray,
    width: Int,
    height: Int,
    cx: Float,
    cy: Float,
    radius: Float,
    rpm: Float,
    reading: ClusterReading,
    density: Float,
    measurer: TextMeasurer,
): List<String> {
    val plates = readoutPlates(reading, radius, Density(density), measurer)
    val deg = Math.toRadians(LfaMath.needleDegrees(rpm).toDouble())
    val dx = cos(deg).toFloat()
    val dy = sin(deg).toFloat()
    var darkRun = 0
    var darkAt = 0f
    var r = 0.08f
    while (r <= 0.86f) {
        val x = cx + dx * radius * r
        val y = cy + dy * radius * r
        if (!covered(x, y, cx, cy, radius, plates)) {
            val lum = axisLuminance(pixels, width, height, x, y, -dy, dx)
            if (lum <= 100) {
                if (darkRun == 0) darkAt = r
                darkRun++
                if (darkRun >= 2) return listOf("$label needle missing at ${"%.2f".format(darkAt)} R")
            } else {
                darkRun = 0
            }
        } else {
            darkRun = 0
        }
        r += 0.01f
    }
    return emptyList()
}

private fun hubBandFailures(
    label: String,
    pixels: IntArray,
    width: Int,
    height: Int,
    cx: Float,
    cy: Float,
    radius: Float,
    rpm: Float,
    reading: ClusterReading,
    density: Float,
    measurer: TextMeasurer,
): List<String> {
    val plates = readoutPlates(reading, radius, Density(density), measurer)
    val deg = Math.toRadians(LfaMath.needleDegrees(rpm).toDouble())
    val dx = cos(deg).toFloat()
    val dy = sin(deg).toFloat()
    val failures = mutableListOf<String>()
    var r = 0.15f
    while (r <= 0.201f) {
        val x = cx + dx * radius * r
        val y = cy + dy * radius * r
        if (!covered(x, y, cx, cy, radius, plates)) {
            val lum = axisLuminance(pixels, width, height, x, y, -dy, dx)
            if (lum <= 100) failures += "$label blade missing at ${"%.2f".format(r)} R outside the hub"
        }
        r += 0.01f
    }
    return failures
}

private fun covered(
    x: Float,
    y: Float,
    cx: Float,
    cy: Float,
    radius: Float,
    plates: List<dev.is300h.obd.lfa.ReadoutPlate>,
): Boolean {
    val px = (x - cx) / radius
    val py = (y - cy) / radius
    val hub = abs(px) < 0.15f && py in 0.11f..0.21f
    if (hub) return true
    return plates.any { plate ->
        px in (plate.left - READOUT_PAD)..(plate.right + READOUT_PAD) &&
            py in (plate.top - READOUT_PAD)..(plate.bottom + READOUT_PAD)
    }
}

private fun render(
    width: Int,
    height: Int,
    density: Float,
    reading: ClusterReading,
    pose: ClusterPose,
): IntArray {
    val scene = ImageComposeScene(width = width, height = height, density = Density(density)) {
        LfaCluster(reading, pose)
    }
    try {
        val image = scene.render(0L)
        val bitmap = Bitmap.makeFromImage(image)
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                pixels[y * width + x] = bitmap.getColor(x, y)
            }
        }
        return pixels
    } finally {
        scene.close()
    }
}

private fun axisLuminance(
    pixels: IntArray,
    width: Int,
    height: Int,
    x: Float,
    y: Float,
    px: Float,
    py: Float,
): Int {
    var best = 0
    for (k in -3..3) {
        val ix = (x + px * k).roundToInt()
        val iy = (y + py * k).roundToInt()
        if (ix !in 0 until width || iy !in 0 until height) continue
        if (hypot(k.toFloat(), 0f) > 3.1f) continue
        val color = pixels[iy * width + ix]
        val red = (color shr 16) and 0xFF
        val green = (color shr 8) and 0xFF
        val blue = color and 0xFF
        val lum = (red + green + blue) / 3
        if (lum > best) best = lum
    }
    return best
}
