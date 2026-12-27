package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.DialPlace
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.Needle
import dev.is300h.obd.lfa.READOUT_R
import org.jetbrains.skia.Bitmap
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

internal const val DENSITY = 2f

internal class Case(val name: String, val width: Int, val height: Int, val pose: ClusterPose)

internal fun changedInside(a: IntArray, b: IntArray, case: Case, place: DialPlace): Int {
    val r = place.radius * READOUT_R - 2f
    var changed = 0
    for (y in (place.center.y - r).roundToInt()..(place.center.y + r).roundToInt()) {
        for (x in (place.center.x - r).roundToInt()..(place.center.x + r).roundToInt()) {
            if (hypot(x - place.center.x, y - place.center.y) > r) continue
            if (a[y * case.width + x] != b[y * case.width + x]) changed++
        }
    }
    return changed
}

internal fun render(case: Case, reading: ClusterReading, needle: Needle): IntArray {
    val scene = ImageComposeScene(case.width, case.height, Density(DENSITY)) {
        WithClusterFont { LfaCluster(reading, case.pose, needle) }
    }
    try {
        val bitmap = Bitmap.makeFromImage(scene.render(0L))
        return IntArray(case.width * case.height) { bitmap.getColor(it % case.width, it / case.width) }
    } finally {
        scene.close()
    }
}

/** First radius where the blade is dark, or null when it is lit along its whole visible length. */
internal fun needleGap(pixels: IntArray, case: Case, place: DialPlace, rpm: Float): Float? {
    val a = Math.toRadians(LfaMath.needleDegrees(rpm).toDouble())
    var r = 0.60f
    while (r <= 0.78f) {
        val x = (place.center.x + cos(a).toFloat() * place.radius * r).roundToInt()
        val y = (place.center.y + sin(a).toFloat() * place.radius * r).roundToInt()
        val c = pixels[y * case.width + x]
        val lum = ((c shr 16 and 0xFF) + (c shr 8 and 0xFF) + (c and 0xFF)) / 3
        if (lum < 170) return r
        r += 0.01f
    }
    return null
}
