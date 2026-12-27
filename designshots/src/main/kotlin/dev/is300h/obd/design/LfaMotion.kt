package dev.is300h.obd.design

import androidx.compose.foundation.layout.height
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.is300h.obd.cluster.LfaLight
import dev.is300h.obd.cluster.LfaSlide
import dev.is300h.obd.cluster.LfaStartup
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.Needle
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

private const val FPS = 30

/** Start-up, a drive, and two menus as numbered frames for a video. */
internal fun renderMotion(out: File) {
    val frames = File(out, "frames").apply {
        mkdirs()
        listFiles()?.forEach { it.delete() }
    }
    val duration = 14.4f
    val count = (duration * FPS).toInt()
    var reading by mutableStateOf(ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P", packKw = 0f))
    var pose by mutableStateOf(ClusterPose(startup = 0f))
    val needle = Needle(0f)
    val scene = ImageComposeScene(width = 1280, height = 720, density = Density(1.35f)) {
        WithClusterFont { LfaCluster(reading, pose, needle) }
    }
    try {
        for (i in 0 until count) {
            val t = i / FPS.toFloat()
            val next = frameAt(t)
            reading = next.first
            val rpm = if (next.second.startup < 1f) LfaStartup.needleRpm(next.second.startup, reading.rpm) else reading.rpm
            pose = next.second
            needle.rpm = rpm
            needle.trail = LfaLight.trailFollow(needle.trail, rpm, 1f / FPS)
            needle.flicker = i
            val image = scene.render(i * 1_000_000_000L / FPS)
            val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
            File(frames, "frame_%04d.png".format(i)).writeBytes(data.bytes)
            if (i % 30 == 0) println("frame $i / $count")
        }
    } finally {
        scene.close()
    }
    println(frames.absolutePath)
}

private fun frameAt(t: Float): Pair<ClusterReading, ClusterPose> {
    val startupEnd = LfaStartup.DURATION_MS / 1000f
    val startup = (t / startupEnd).coerceIn(0f, 1f)
    val reading = when {
        t < startupEnd -> ClusterReading(rpm = 780f, speedKmh = 0f, gear = "P", packKw = 0f)
        t < 6.0f -> {
            // Hold the settled startup reading, then ease into the drive sweep. Avoids a jump at 5.0 s.
            val u = ((t - startupEnd) / (6.0f - startupEnd)).coerceIn(0f, 1f)
            ClusterReading(
                rpm = 780f + 320f * u,
                speedKmh = 40f * u,
                packKw = 6f * u,
                gear = if (40f * u < 1f) "P" else "D",
            )
        }
        t < 8.6f -> driveReading(t)
        else -> driveReading(8.6f)
    }
    data class Step(val at: Float, val menu: ClusterMenu, val opening: Boolean)
    val steps = listOf(
        Step(8.7f, ClusterMenu.HYBRID, true),
        Step(11.1f, ClusterMenu.BATTERY, true),
        Step(12.6f, ClusterMenu.DASHBOARD, false),
    )
    val current = steps.lastOrNull { t >= it.at }
    val menu = current?.menu ?: ClusterMenu.DASHBOARD
    val slide = when {
        current == null -> 0f
        current.opening && current.menu == ClusterMenu.HYBRID -> {
            val elapsed = (t - current.at) * 1000f
            if (elapsed >= LfaSlide.settledMs()) 1f else LfaSlide.out(elapsed)
        }
        current.opening -> 1f
        else -> LfaSlide.back((t - current.at) * 1000f).let { if ((t - current.at) * 1000f >= LfaSlide.settledMs()) 0f else it }
    }
    return reading to ClusterPose(
        startup = if (t < startupEnd) startup else 1f,
        slide = slide,
        menu = menu,
    )
}
