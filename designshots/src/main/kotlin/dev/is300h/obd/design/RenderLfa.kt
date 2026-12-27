package dev.is300h.obd.design

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
private const val PHONE_DENSITY = 3.1875f
private val STATUS_BAR = 36.dp
private val NAV_BAR = 48.dp

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "lfa-shots").apply { mkdirs() }
    val mode = args.getOrNull(1) ?: "all"
    if (mode != "motion") renderStills(out)
    if (mode != "stills") renderMotion(out)
}

private fun renderStills(out: File) {
    val phone = PHONE_DENSITY
    still(out, "lfa-phone-landscape-idle.png", 3168, 1440, phone, ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f), ClusterPose())
    still(out, "lfa-phone-landscape-mid.png", 3168, 1440, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose())
    still(out, "lfa-phone-landscape-normal-mid.png", 3168, 1440, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose())
    still(out, "lfa-phone-landscape-sport-mid.png", 3168, 1440, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose(sport = true))
    still(out, "lfa-phone-landscape-redline.png", 3168, 1440, phone, ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f), ClusterPose())
    still(out, "lfa-phone-landscape-normal-redline.png", 3168, 1440, phone, ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f), ClusterPose())
    still(out, "lfa-phone-landscape-sport-redline.png", 3168, 1440, phone, ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f), ClusterPose(sport = true))
    still(out, "lfa-phone-landscape-hybrid.png", 3168, 1440, phone, driveReading(7.2f), menuPose(ClusterMenu.HYBRID))
    still(out, "lfa-phone-landscape-battery.png", 3168, 1440, phone, driveReading(7.2f), menuPose(ClusterMenu.BATTERY))
    still(out, "lfa-phone-landscape-alerts.png", 3168, 1440, phone, warningReading(), menuPose(ClusterMenu.ALERTS))
    still(out, "lfa-phone-portrait-idle.png", 1440, 3168, phone, ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f), ClusterPose())
    still(out, "lfa-phone-portrait-mid.png", 1440, 3168, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose())
    still(out, "lfa-phone-portrait-sport-mid.png", 1440, 3168, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose(sport = true))
    still(out, "lfa-phone-portrait-redline.png", 1440, 3168, phone, ClusterReading(rpm = 6800f, speedKmh = 118f, gear = "D", packKw = 28f), ClusterPose())
    still(out, "lfa-phone-portrait-hybrid.png", 1440, 3168, phone, driveReading(7.2f), menuPose(ClusterMenu.HYBRID))
    still(out, "lfa-phone-portrait-battery.png", 1440, 3168, phone, driveReading(7.2f), menuPose(ClusterMenu.BATTERY))
    still(out, "lfa-phone-startup-dots.png", 3168, 1440, phone, ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P"), ClusterPose(startup = 0.36f))
    still(out, "lfa-phone-portrait-startup.png", 1440, 3168, phone, ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P"), ClusterPose(startup = 0.36f))
    for (menu in listOf(ClusterMenu.AUDIO, ClusterMenu.ALERTS, ClusterMenu.TRIP, ClusterMenu.SETTINGS)) {
        val tag = menu.name.lowercase()
        val reading = if (menu == ClusterMenu.ALERTS) warningReading() else driveReading(7.2f)
        still(out, "lfa-phone-landscape-$tag.png", 3168, 1440, phone, reading, menuPose(menu))
        still(out, "lfa-phone-portrait-$tag.png", 1440, 3168, phone, reading, menuPose(menu))
    }
    stillBars(out, "lfa-phone-landscape-system-bars.png", 3168, 1440, phone, ClusterReading(rpm = 850f, speedKmh = 0f, gear = "P", packKw = 0f), ClusterPose())
    stillBars(out, "lfa-phone-portrait-system-bars.png", 1440, 3168, phone, ClusterReading(rpm = 3600f, speedKmh = 64f, gear = "D", packKw = 12f), ClusterPose())
}

private fun renderMotion(out: File) {
    val frames = File(out, "frames").apply {
        mkdirs()
        listFiles()?.forEach { it.delete() }
    }
    val duration = 14.4f
    val count = (duration * FPS).toInt()
    var reading by mutableStateOf(ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P", packKw = 0f))
    var pose by mutableStateOf(ClusterPose(startup = 0f))
    val scene = ImageComposeScene(width = 1280, height = 720, density = Density(1.35f)) {
        LfaCluster(reading, pose)
    }
    try {
        var lastSlide = 0f
        for (i in 0 until count) {
            val t = i / FPS.toFloat()
            val next = frameAt(t, lastSlide)
            reading = next.first
            pose = next.second
            lastSlide = pose.slide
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

private fun menuPose(menu: ClusterMenu) = ClusterPose(slide = 1f, menu = menu, previousMenu = ClusterMenu.DASHBOARD)

private fun warningReading() = ClusterReading(
    rpm = 3600f,
    speedKmh = 64f,
    gear = "D",
    packKw = 12f,
    coolantC = 108f,
    volts = 11.7f,
    warnBattery = true,
    warnCheckEngine = true,
    warnCoolant = true,
    alerts = listOf(
        dev.is300h.obd.lfa.ClusterAlert("HIGH", "Coolant 108 °C", "Above 105 °C"),
        dev.is300h.obd.lfa.ClusterAlert("HIGH", "12 V system 11.70 V", "Below 12.1 V"),
        dev.is300h.obd.lfa.ClusterAlert("HIGH", "Check engine", "Stored DTC present"),
        dev.is300h.obd.lfa.ClusterAlert("WATCH", "HV battery 46 °C", "Above 45 °C threshold"),
    ),
)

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
    write(scene, dir, name, 0L)
}

private fun stillBars(
    dir: File,
    name: String,
    width: Int,
    height: Int,
    density: Float,
    reading: ClusterReading,
    pose: ClusterPose,
) {
    val scene = ImageComposeScene(width = width, height = height, density = Density(density)) {
        PhoneWithSystemBars(reading, pose)
    }
    write(scene, dir, name, 0L)
}

@Composable
private fun PhoneWithSystemBars(reading: ClusterReading, pose: ClusterPose) {
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        LfaCluster(
            reading,
            pose,
            modifier = Modifier.fillMaxSize().padding(top = STATUS_BAR, bottom = NAV_BAR),
        )
        Box(
            Modifier.fillMaxWidth().height(STATUS_BAR).background(Color(0xFF12161C)),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text("19:52", color = Color(0xFFE6EBEF), fontSize = 13.sp, modifier = Modifier.padding(start = 18.dp))
        }
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(NAV_BAR).background(Color(0xFF12161C)),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.layout.Row(
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(14.dp).background(Color(0xFFD5DCE3), RoundedCornerShape(2.dp)))
                Box(Modifier.size(16.dp).background(Color(0xFFD5DCE3), CircleShape))
                Box(Modifier.size(width = 18.dp, height = 12.dp).background(Color(0xFFD5DCE3), RoundedCornerShape(2.dp)))
            }
        }
    }
}

private fun write(scene: ImageComposeScene, dir: File, name: String, nanos: Long) {
    try {
        val image = scene.render(nanos)
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        File(dir, name).writeBytes(data.bytes)
    } finally {
        scene.close()
    }
    println(File(dir, name).absolutePath)
}

private fun frameAt(t: Float, lastSlide: Float): Pair<ClusterReading, ClusterPose> {
    val startupEnd = LfaMath.STARTUP_MS / 1000f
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
    data class Step(val at: Float, val menu: ClusterMenu, val previous: ClusterMenu, val opening: Boolean)
    val steps = listOf(
        Step(8.7f, ClusterMenu.HYBRID, ClusterMenu.DASHBOARD, true),
        Step(11.1f, ClusterMenu.BATTERY, ClusterMenu.HYBRID, true),
        Step(12.6f, ClusterMenu.DASHBOARD, ClusterMenu.BATTERY, false),
    )
    val current = steps.lastOrNull { t >= it.at }
    val menu = current?.menu ?: ClusterMenu.DASHBOARD
    val previous = current?.previous ?: ClusterMenu.DASHBOARD
    val slide = when {
        current == null -> 0f
        current.opening && current.menu == ClusterMenu.HYBRID -> {
            val elapsed = (t - current.at) * 1000f
            if (elapsed >= LfaMath.slideSettledMs()) 1f else LfaMath.slideOut(elapsed)
        }
        current.opening -> 1f
        else -> LfaMath.slideBack((t - current.at) * 1000f).let { if ((t - current.at) * 1000f >= LfaMath.slideSettledMs()) 0f else it }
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

private fun driveReading(t: Float): ClusterReading {
    val u = ((t - 6.0f) / 3.0f).coerceIn(0f, 1f)
    val rpm = 1100f + 4700f * sin(u * Math.PI).toFloat()
    val speed = 40f + 42f * u
    return ClusterReading(rpm = rpm, speedKmh = speed, packKw = 6f + 12f * u, gear = "D")
}
