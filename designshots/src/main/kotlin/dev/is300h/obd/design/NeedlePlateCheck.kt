package dev.is300h.obd.design

import androidx.compose.ui.unit.Density
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.Needle
import dev.is300h.obd.lfa.dialPlace
import kotlin.system.exitProcess

/**
 * Two promises about the dial, checked on pixels at every 1,000 r/min and in both orientations:
 * nothing that moves with rpm paints inside the readout circle, and the needle is bright and
 * unbroken from the readouts to its tip.
 */
fun main() {
    val failures = mutableListOf<String>()
    val drive = ClusterReading(speedKmh = 64f, gear = "D", packKw = 12f)
    val cases = listOf(
        Case("landscape", 1980, 900, ClusterPose()),
        Case("landscape sport", 1980, 900, ClusterPose(sport = true)),
        Case("landscape menu", 1980, 900, ClusterPose(slide = 1f, menu = ClusterMenu.HYBRID)),
        Case("portrait", 900, 1980, ClusterPose()),
    )
    for (case in cases) {
        val place = dialPlace(case.width.toFloat(), case.height.toFloat(), case.pose.slide, Density(DENSITY))
        var reference: IntArray? = null
        for (step in 0..8) {
            val rpm = step * 1000f
            // Holding the reading at one rpm keeps the mode text the same; only the light and needle move.
            // The trail lags on every other step, so the electric streak is checked too.
            val needle = Needle(rpm, if (step % 2 == 0) rpm else rpm - 900f, step)
            val pixels = render(case, drive.copy(rpm = 3000f), needle)
            val first = reference ?: pixels.also { reference = it }
            val changed = changedInside(first, pixels, case, place)
            if (changed > 0) failures += "${case.name} $rpm r/min changed $changed readout pixels"
            needleGap(pixels, case, place, rpm)?.let { failures += "${case.name} $rpm r/min needle dark at $it R" }
        }
    }
    if (failures.isNotEmpty()) {
        failures.forEach { println("FAIL $it") }
        exitProcess(1)
    }
    println("needle plate check passed")
}
