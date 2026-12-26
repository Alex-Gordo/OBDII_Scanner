package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.readoutPlates
import org.jetbrains.skia.Bitmap
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.system.exitProcess

/**
 * Renders the dial at 0, 1000, ... 8000 rpm.
 * Readout-plate pixels must not change with rpm, and the needle must stay
 * continuous from 0.10 R to 0.85 R outside those plates.
 */
fun main() {
    // Same landscape phone frame the review measures.
    val width = 3168
    val height = 1440
    val density = 3.1875f
    val diameter = height * 0.57f
    val radius = diameter / 2f
    val cx = width * 0.50f
    val cy = height * 0.48f
    val frames = (0..8).map { step ->
        val rpm = step * 1000f
        rpm to render(width, height, density, rpm)
    }
    val reference = frames.first().second
    val failures = mutableListOf<String>()
    val sample = ClusterReading(rpm = 0f, speedKmh = 64f, gear = "D", packKw = 12f, connected = false)
    val measurer = TextMeasurer(createFontFamilyResolver(), Density(density), LayoutDirection.Ltr)
    val plates = readoutPlates(sample, radius, Density(density), measurer)
    for ((rpm, pixels) in frames) {
        var changed = 0
        for (plate in plates) {
            val left = (cx + plate.left * radius).roundToInt() + 2
            val right = (cx + plate.right * radius).roundToInt() - 2
            val top = (cy + plate.top * radius).roundToInt() + 2
            val bottom = (cy + plate.bottom * radius).roundToInt() - 2
            for (y in top..bottom) {
                for (x in left..right) {
                    if (pixels[y * width + x] != reference[y * width + x]) changed++
                }
            }
        }
        if (changed > 0) failures += "rpm $rpm changed $changed readout-plate pixels"
        val gap = needleGap(pixels, width, height, cx, cy, radius, rpm, plates)
        if (gap != null) failures += "rpm $rpm needle gap at ${"%.2f".format(gap)} R"
    }
    if (failures.isNotEmpty()) {
        failures.forEach { println("FAIL $it") }
        exitProcess(1)
    }
    println("needle plate check passed for ${frames.size} rpm steps")
}

private fun render(width: Int, height: Int, density: Float, rpm: Float): IntArray {
    val scene = ImageComposeScene(width = width, height = height, density = Density(density)) {
        LfaCluster(
            // connected=false keeps the needle visible at 0 rpm; EV mode hides it.
            ClusterReading(rpm = rpm, speedKmh = 64f, gear = "D", packKw = 12f, connected = false),
            ClusterPose(needleRpm = rpm),
        )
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

private fun needleGap(
    pixels: IntArray,
    width: Int,
    height: Int,
    cx: Float,
    cy: Float,
    radius: Float,
    rpm: Float,
    plates: List<dev.is300h.obd.lfa.ReadoutPlate>,
): Float? {
    val deg = Math.toRadians(LfaMath.needleDegrees(rpm).toDouble())
    val dx = cos(deg).toFloat()
    val dy = sin(deg).toFloat()
    var darkRun = 0
    var darkAt = 0f
    var r = 0.10f
    while (r <= 0.85f) {
        val x = cx + dx * radius * r
        val y = cy + dy * radius * r
        val inPlate = plates.any { plate ->
            val px = (x - cx) / radius
            val py = (y - cy) / radius
            px in (plate.left - 0.03f)..(plate.right + 0.03f) && py in (plate.top - 0.03f)..(plate.bottom + 0.03f)
        }
        val hub = abs(pxFrac(x, cx, radius)) < 0.16f && pxFrac(y, cy, radius) in 0.10f..0.22f
        if (!inPlate && !hub) {
            if (!brightNear(pixels, width, height, x, y)) {
                if (darkRun == 0) darkAt = r
                darkRun++
                if (darkRun >= 3) return darkAt
            } else {
                darkRun = 0
            }
        } else {
            darkRun = 0
        }
        r += 0.01f
    }
    return null
}

private fun pxFrac(value: Float, origin: Float, radius: Float) = (value - origin) / radius

private fun brightNear(pixels: IntArray, width: Int, height: Int, x: Float, y: Float): Boolean {
    val ix = x.roundToInt()
    val iy = y.roundToInt()
    for (oy in -2..2) {
        for (ox in -2..2) {
            val px = ix + ox
            val py = iy + oy
            if (px !in 0 until width || py !in 0 until height) continue
            if (hypot(ox.toFloat(), oy.toFloat()) > 2.2f) continue
            val color = pixels[py * width + px]
            val red = (color shr 16) and 0xFF
            val green = (color shr 8) and 0xFF
            val blue = color and 0xFF
            if (red + green + blue > 280) return true
        }
    }
    return false
}
