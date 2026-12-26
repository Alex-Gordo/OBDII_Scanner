package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.is300h.obd.cluster.LfaMath
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

private const val FPS = 30

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "lfa-shots").apply { mkdirs() }
    val frames = File(out, "frames").apply { mkdirs() }

    still(out, "lfa-landscape-dashboard.png", 1920, 1080, 1.5f, ClusterReading(rpm = 3400f, speedKmh = 57f, gear = "D", packKw = 8f), ClusterPose())
    still(out, "lfa-landscape-idle.png", 1920, 1080, 1.5f, ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f), ClusterPose())
    still(out, "lfa-landscape-mid.png", 1920, 1080, 1.5f, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose())
    still(out, "lfa-landscape-redline.png", 1920, 1080, 1.5f, ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f), ClusterPose())
    still(out, "lfa-landscape-ev.png", 1920, 1080, 1.5f, evReading(), ClusterPose())
    still(out, "lfa-landscape-hybrid.png", 1920, 1080, 1.5f, driveReading(7.2f), menuPose(ClusterMenu.HYBRID))
    still(out, "lfa-landscape-battery.png", 1920, 1080, 1.5f, driveReading(7.2f), menuPose(ClusterMenu.BATTERY))
    still(out, "lfa-landscape-audio.png", 1920, 1080, 1.5f, driveReading(7.2f), menuPose(ClusterMenu.AUDIO))
    still(out, "lfa-landscape-alerts.png", 1920, 1080, 1.5f, driveReading(7.2f), menuPose(ClusterMenu.ALERTS))
    still(out, "lfa-landscape-trip.png", 1920, 1080, 1.5f, driveReading(7.2f), menuPose(ClusterMenu.TRIP))
    still(out, "lfa-portrait-dashboard.png", 1080, 1920, 2.4f, ClusterReading(rpm = 3400f, speedKmh = 57f, gear = "D", packKw = 8f), ClusterPose())
    still(out, "lfa-portrait-hybrid.png", 1080, 1920, 2.4f, driveReading(7.2f), menuPose(ClusterMenu.HYBRID))
    still(out, "lfa-startup-dots.png", 1920, 1080, 1.5f, ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P"), ClusterPose(startup = 0.32f))
    still(out, "lfa-startup-ring.png", 1920, 1080, 1.5f, ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P"), ClusterPose(startup = 0.70f))
    still(out, "lfa-startup-sweep.png", 1920, 1080, 1.5f, ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P"), ClusterPose(startup = 0.74f))
    still(out, "lfa-slide-peak.png", 1920, 1080, 1.5f, driveReading(7.2f), ClusterPose(slide = LfaMath.SLIDE_OVERSHOOT, menu = ClusterMenu.HYBRID))
    if (args.getOrNull(1) == "stills") return

    val duration = 17.6f
    val count = (duration * FPS).toInt()
    var lastSlide = 0f
    for (i in 0 until count) {
        val t = i / FPS.toFloat()
        val (reading, pose) = frameAt(t, lastSlide)
        lastSlide = pose.slide
        still(frames, "frame_%04d.png".format(i), 1280, 720, 1.35f, reading, pose)
        if (i % 30 == 0) println("frame $i / $count")
    }
    println(frames.absolutePath)
}

private fun menuPose(menu: ClusterMenu) = ClusterPose(slide = 1f, menu = menu, previousMenu = ClusterMenu.DASHBOARD)

private fun still(
    dir: File,
    name: String,
    width: Int,
    height: Int,
    density: Float,
    reading: ClusterReading,
    pose: ClusterPose,
) {
    val scene = ImageComposeScene(width = width, height = height, density = Density(density)) {
        LfaCluster(reading, pose)
    }
    try {
        val image = scene.render(System.nanoTime())
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        File(dir, name).writeBytes(data.bytes)
    } finally {
        scene.close()
    }
    if (!name.startsWith("frame_")) println(File(dir, name).absolutePath)
}

private fun frameAt(t: Float, lastSlide: Float): Pair<ClusterReading, ClusterPose> {
    val startupEnd = LfaMath.STARTUP_MS / 1000f
    val startup = (t / startupEnd).coerceIn(0f, 1f)
    val reading = when {
        t < startupEnd -> ClusterReading(rpm = 780f, speedKmh = 0f, gear = "P", packKw = 0f)
        t < startupEnd + 1.8f -> evReading()
        t < 10.0f -> driveReading(t)
        else -> driveReading(8.4f)
    }
    data class Step(val at: Float, val menu: ClusterMenu, val previous: ClusterMenu, val opening: Boolean)
    val steps = listOf(
        Step(10.1f, ClusterMenu.HYBRID, ClusterMenu.DASHBOARD, true),
        Step(11.6f, ClusterMenu.BATTERY, ClusterMenu.HYBRID, true),
        Step(12.9f, ClusterMenu.AUDIO, ClusterMenu.BATTERY, true),
        Step(14.2f, ClusterMenu.ALERTS, ClusterMenu.AUDIO, true),
        Step(15.5f, ClusterMenu.TRIP, ClusterMenu.ALERTS, true),
        Step(16.7f, ClusterMenu.DASHBOARD, ClusterMenu.TRIP, false),
    )
    val current = steps.lastOrNull { t >= it.at }
    val menu = current?.menu ?: ClusterMenu.DASHBOARD
    val previous = current?.previous ?: ClusterMenu.DASHBOARD
    val slide = when {
        current == null -> 0f
        current.opening && current.menu == ClusterMenu.HYBRID -> LfaMath.slideOut((t - current.at) * 1000f)
        current.opening -> 1f
        else -> LfaMath.slideBack((t - current.at) * 1000f)
    }
    val blur = (abs(slide - lastSlide) * 8f).coerceIn(0f, 1f)
    return reading to ClusterPose(
        startup = if (t < startupEnd) startup else 1f,
        slide = slide,
        menu = menu,
        previousMenu = previous,
        blur = blur,
    )
}

private fun evReading() = ClusterReading(rpm = 0f, speedKmh = 34f, packKw = 11f, gear = "D", soc = 61f)

private fun driveReading(t: Float): ClusterReading {
    val u = ((t - 6.0f) / 3.0f).coerceIn(0f, 1f)
    val rpm = 1100f + 4700f * sin(u * Math.PI).toFloat()
    val speed = 40f + 42f * u
    return ClusterReading(rpm = rpm, speedKmh = speed, packKw = 6f + 12f * u, gear = "D")
}
