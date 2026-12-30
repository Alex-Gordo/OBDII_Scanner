package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.is300h.obd.cluster.LfaStartup
import dev.is300h.obd.lfa.ClusterMenu
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.InfoPage
import dev.is300h.obd.lfa.LfaCluster
import dev.is300h.obd.lfa.Needle
import dev.is300h.obd.lfa.SoundStatus
import java.io.File
import org.jetbrains.skia.EncodedImageFormat

/** `-Ponly=portrait-battery,redline` renders just the stills whose name contains one of these. */
private val only = System.getProperty("only")?.split(",").orEmpty()

private class Still(
    val name: String,
    val reading: ClusterReading,
    val pose: ClusterPose = ClusterPose(),
    val needle: Needle = Needle(LfaStartup.needleRpm(pose.startup, reading.rpm)),
    val systemBars: Boolean = false,
    /** A 360 × 640 dp phone with text at 130 %, instead of a 3168 × 1440 one. */
    val small: Boolean = false,
)

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "lfa-shots").apply { mkdirs() }
    val mode = args.getOrNull(1) ?: "all"
    if (mode != "motion") stills().forEach { render(it, out) }
    if (mode != "stills") renderMotion(out)
}

private fun stills(): List<Still> {
    val sport = ClusterPose(sport = true)
    val parked = ClusterReading(rpm = 0f, speedKmh = 0f, gear = "P")
    val special = listOf(
        Still("portrait-ev", ClusterReading(rpm = 0f, speedKmh = 38f, packKw = 9f)),
        Still("portrait-live-missing", noReplyReading()),
        Still("landscape-streak-rising", ClusterReading(rpm = 3400f, speedKmh = 48f, packKw = 14f), needle = Needle(3400f, 1800f, 3)),
        Still("landscape-streak-falling", ClusterReading(rpm = 4300f, speedKmh = 92f, packKw = -8f), needle = Needle(4300f, 6700f, 5)),
    )
    return special + listOf("landscape", "portrait").flatMap { side ->
        listOf(
            Still("$side-idle", idleReading()),
            Still("$side-mid", midReading()),
            Still("$side-sport-mid", midReading(), sport),
            Still("$side-redline", redlineReading()),
            Still("$side-sport-redline", redlineReading(), sport),
            Still("$side-sound-on", midReading().copy(demo = false, alerts = emptyList()), ClusterPose(sound = SoundStatus.ON)),
            Still("$side-small-lost", midReading().copy(demo = false, connected = false), ClusterPose(sound = SoundStatus.NO_DATA), small = true),
            Still("$side-info-fuel", midReading(), ClusterPose(info = InfoPage.FUEL)),
            Still("$side-info-electric", midReading(), ClusterPose(info = InfoPage.ELECTRIC)),
            Still("$side-info-power", midReading(), ClusterPose(info = InfoPage.POWER)),
            Still("$side-startup", parked, ClusterPose(startup = 0.36f)),
            Still("$side-small", midReading(), ClusterPose(sound = SoundStatus.NO_DATA), small = true),
            Still("$side-small-battery", warningReading(), ClusterPose(slide = 1f, menu = ClusterMenu.BATTERY), small = true),
            Still("$side-small-alerts", warningReading(), ClusterPose(slide = 1f, menu = ClusterMenu.ALERTS), small = true),
            Still("$side-urgent", urgentReading()),
            Still("$side-small-urgent", urgentReading(), small = true),
            Still("$side-system-bars", midReading(), systemBars = true),
        ) + ClusterMenu.entries.drop(1).map { menu ->
            val reading = if (menu == ClusterMenu.ALERTS) warningReading() else driveReading(7.2f)
            Still("$side-${menu.name.lowercase()}", reading, ClusterPose(slide = 1f, menu = menu))
        }
    }
}

private fun render(still: Still, dir: File) {
    if (only.isNotEmpty() && only.none { it in still.name }) return
    val wide = still.name.startsWith("landscape")
    val long = if (still.small) 1280 else 3168
    val short = if (still.small) 720 else 1440
    val density = if (still.small) Density(2f, 1.3f) else Density(3.1875f)
    val scene = ImageComposeScene(if (wide) long else short, if (wide) short else long, density) {
        WithClusterFont {
            if (still.systemBars) PhoneWithSystemBars(still.reading, still.pose) else LfaCluster(still.reading, still.pose, still.needle)
        }
    }
    val file = File(dir, "lfa-phone-${still.name}.png")
    try {
        // Extra frames let the menu finish scrolling to its open row.
        for (step in 0L until 4L) scene.render(step * 200_000_000L)
        val data = scene.render(1_000_000_000L).encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        file.writeBytes(data.bytes)
    } finally {
        scene.close()
    }
    println(file.absolutePath)
}
