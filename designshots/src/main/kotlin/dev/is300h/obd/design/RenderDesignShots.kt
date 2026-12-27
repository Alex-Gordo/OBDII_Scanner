package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

private const val WIDTH = 1080
private const val HEIGHT = 1920

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "design-shots").apply { mkdirs() }
    val rendered = mutableMapOf<Pair<DesignDirection, DesignScreen>, File>()
    DesignLooks.all.forEach { look ->
        DesignScreen.entries.forEach { screen ->
            val file = File(out, "design-${look.direction.id}-${screen.id}.png")
            render(look, screen, file)
            rendered[look.direction to screen] = file
            println(file.absolutePath)
        }
    }
    DesignScreen.entries.forEach { screen ->
        val files = DesignDirection.entries.map { rendered.getValue(it to screen) }
        val compare = File(out, "design-compare-${screen.id}.png")
        sideBySide(screen.title, files, DesignDirection.entries.map { it.title }, compare)
        println(compare.absolutePath)
    }
}

private fun render(look: DesignLook, screen: DesignScreen, file: File) {
    val scene = ImageComposeScene(width = WIDTH, height = HEIGHT, density = Density(2.6f)) {
        DesignScreenHost(look, screen)
    }
    try {
        val image = scene.render(System.nanoTime())
        val data = image.encodeToData(EncodedImageFormat.PNG) ?: error("PNG encode failed")
        file.writeBytes(data.bytes)
    } finally {
        scene.close()
    }
}

private fun sideBySide(title: String, files: List<File>, labels: List<String>, out: File) {
    val images = files.map { ImageIO.read(it) }
    val thumbW = 320
    val thumbH = (images.first().height * thumbW) / images.first().width
    val pad = 24
    val header = 72
    val canvas = BufferedImage(pad + files.size * (thumbW + pad), header + thumbH + 56, BufferedImage.TYPE_INT_RGB)
    val g = canvas.createGraphics()
    g.color = Color(0x111111)
    g.fillRect(0, 0, canvas.width, canvas.height)
    g.color = Color.WHITE
    g.font = Font("SansSerif", Font.BOLD, 28)
    g.drawString(title, pad, 46)
    images.forEachIndexed { index, image ->
        val x = pad + index * (thumbW + pad)
        g.drawImage(image, x, header, thumbW, thumbH, null)
        g.font = Font("SansSerif", Font.PLAIN, 16)
        g.drawString(labels[index], x, header + thumbH + 28)
    }
    g.dispose()
    ImageIO.write(canvas, "png", out)
}
