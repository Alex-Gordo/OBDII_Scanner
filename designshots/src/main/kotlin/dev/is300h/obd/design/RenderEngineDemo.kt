package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import dev.is300h.obd.audio.V10Synth
import dev.is300h.obd.lfa.ClusterPose
import dev.is300h.obd.lfa.ClusterReading
import dev.is300h.obd.lfa.LfaCluster
import org.jetbrains.skia.EncodedImageFormat
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val FPS = 30
private const val SAMPLE_RATE = 48_000
private const val SECONDS = 12f

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "engine-demo").apply { mkdirs() }
    val frames = File(out, "frames").apply { mkdirs() }
    val wav = File(out, "v10-demo.wav")
    writeWav(wav, renderAudio())
    if (args.getOrNull(1) == "audio") {
        println(wav.absolutePath)
        return
    }
    val count = (SECONDS * FPS).toInt()
    for (i in 0 until count) {
        val t = i / FPS.toFloat()
        val rpm = demoRpm(t)
        val reading = ClusterReading(
            rpm = rpm,
            speedKmh = 0f,
            gear = "P",
            packKw = if (rpm < 400f) 0f else 4f + rpm / 400f,
            connected = true,
            demo = true,
        )
        still(frames, "frame_%04d.png".format(i), reading)
        if (i % 30 == 0) println("frame $i / $count")
    }
    println(wav.absolutePath)
    println(frames.absolutePath)
}

/** Parked demo: EV silence, idle, climb, limiter, then a lift-off with crackle. */
fun demoRpm(t: Float): Float = when {
    t < 1.4f -> 0f
    t < 2.6f -> 900f
    t < 6.4f -> 900f + (t - 2.6f) / 3.8f * 5_500f
    t < 7.6f -> 6_400f
    t < 10.4f -> 6_400f - (t - 7.6f) / 2.8f * 5_200f
    else -> 1_100f
}

private fun renderAudio(): ShortArray {
    val synth = V10Synth(SAMPLE_RATE, seed = 11)
    val total = (SECONDS * SAMPLE_RATE).toInt()
    val out = ShortArray(total)
    val chunk = 480
    var written = 0
    while (written < total) {
        val t = written / SAMPLE_RATE.toFloat()
        val rpm = demoRpm(t)
        val load = when {
            rpm < 400f -> 0.05f
            t >= 7.6f -> 0.08f
            else -> 0.25f + (rpm / 8_000f) * 0.7f
        }
        synth.setTarget(rpm, load, volume = 0.9f, audible = true)
        val n = minOf(chunk, total - written)
        val part = synth.render(n)
        part.copyInto(out, written)
        written += n
    }
    return out
}

private fun still(dir: File, name: String, reading: ClusterReading) {
    val scene = ImageComposeScene(width = 1280, height = 720, density = Density(1.35f)) {
        WithClusterFont { LfaCluster(reading, ClusterPose()) }
    }
    try {
        val image = scene.render(System.nanoTime())
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        File(dir, name).writeBytes(data.bytes)
    } finally {
        scene.close()
    }
}

private fun writeWav(file: File, samples: ShortArray) {
    val dataBytes = samples.size * 2
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray())
    header.putInt(36 + dataBytes)
    header.put("WAVE".toByteArray())
    header.put("fmt ".toByteArray())
    header.putInt(16)
    header.putShort(1)
    header.putShort(1)
    header.putInt(SAMPLE_RATE)
    header.putInt(SAMPLE_RATE * 2)
    header.putShort(2)
    header.putShort(16)
    header.put("data".toByteArray())
    header.putInt(dataBytes)
    val pcm = ByteBuffer.allocate(dataBytes).order(ByteOrder.LITTLE_ENDIAN)
    samples.forEach { pcm.putShort(it) }
    file.writeBytes(header.array() + pcm.array())
}
