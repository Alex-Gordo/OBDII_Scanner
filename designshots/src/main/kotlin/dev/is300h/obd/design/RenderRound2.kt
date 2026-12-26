package dev.is300h.obd.design

import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import org.jetbrains.skia.EncodedImageFormat
import java.awt.Color
import java.awt.Font
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

fun main(args: Array<String>) {
    val out = File(args.firstOrNull() ?: "design-shots").apply { mkdirs() }
    val portraits = mutableMapOf<Pair<Round2Direction, Round2Screen>, File>()
    val landscapes = mutableMapOf<Round2Direction, File>()
    Round2Looks.all.forEach { look ->
        Round2Screen.entries.forEach { screen ->
            val file = File(out, "r2-${look.direction.id}-${screen.id}.png")
            render(look, screen, landscape = false, width = 1080, height = 2200, file)
            portraits[look.direction to screen] = file
            println(file.absolutePath)
        }
        val land = File(out, "r2-${look.direction.id}-dashboard-landscape.png")
        render(look, Round2Screen.DASHBOARD, landscape = true, width = 2200, height = 1080, land)
        landscapes[look.direction] = land
        println(land.absolutePath)
        val hero = File(out, "r2-hero-${look.direction.id}.png")
        heroImage(look.direction.title, land, portraits.getValue(look.direction to Round2Screen.OVERVIEW), hero)
        println(hero.absolutePath)
    }
    Round2Screen.entries.forEach { screen ->
        val files = Round2Direction.entries.map { portraits.getValue(it to screen) }
        val compare = File(out, "r2-compare-${screen.id}.png")
        sideBySide(screen.title, files, Round2Direction.entries.map { it.title }, compare)
        println(compare.absolutePath)
    }
    val landCompare = File(out, "r2-compare-dashboard-landscape.png")
    sideBySide("Dashboard landscape", Round2Direction.entries.map { landscapes.getValue(it) }, Round2Direction.entries.map { it.title }, landCompare)
    println(landCompare.absolutePath)
}

private fun render(look: Round2Look, screen: Round2Screen, landscape: Boolean, width: Int, height: Int, file: File) {
    val scene = ImageComposeScene(width = width, height = height, density = Density(2.35f)) {
        Round2Host(look, screen, landscape)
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
    val thumbW = 280
    val thumbH = (images.first().height * thumbW) / images.first().width
    val pad = 18
    val header = 64
    val canvas = BufferedImage(pad + files.size * (thumbW + pad), header + thumbH + 48, BufferedImage.TYPE_INT_RGB)
    val g = canvas.createGraphics()
    g.color = Color(0x111111)
    g.fillRect(0, 0, canvas.width, canvas.height)
    g.color = Color.WHITE
    g.font = Font("SansSerif", Font.BOLD, 26)
    g.drawString(title, pad, 42)
    images.forEachIndexed { index, image ->
        val x = pad + index * (thumbW + pad)
        g.drawImage(image, x, header, thumbW, thumbH, null)
        g.font = Font("SansSerif", Font.PLAIN, 14)
        g.drawString(labels[index], x, header + thumbH + 26)
    }
    g.dispose()
    ImageIO.write(canvas, "png", out)
}

private fun heroImage(title: String, landscape: File, overview: File, out: File) {
    val land = ImageIO.read(landscape)
    val over = ImageIO.read(overview)
    val canvas = BufferedImage(1800, 980, BufferedImage.TYPE_INT_RGB)
    val g = canvas.createGraphics()
    g.color = Color(0x101010)
    g.fillRect(0, 0, canvas.width, canvas.height)
    g.color = Color.WHITE
    g.font = Font("SansSerif", Font.BOLD, 32)
    g.drawString(title, 28, 48)
    g.drawImage(land, 28, 70, 1100, 540, null)
    g.drawImage(over, 1160, 70, 600, 860, null)
    g.dispose()
    ImageIO.write(canvas, "png", out)
}
