package dev.is300h.obd.report

import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File

/** Simple text PDF for used-car and health reports. */
object PdfReport {
    fun write(file: File, title: String, body: String) {
        val doc = PdfDocument()
        val paint = Paint().apply { textSize = 11f }
        val titlePaint = Paint().apply { textSize = 16f; isFakeBoldText = true }
        val pageWidth = 595 - 2 * 40f
        val lines = body.lines()
            .let { if (it.firstOrNull() == title) it.drop(1) else it }
            .flatMap { wrapLine(it) { part -> paint.measureText(part) <= pageWidth } }
        var pageNumber = 1
        var index = 0
        while (index < lines.size) {
            val page = doc.startPage(PdfDocument.PageInfo.Builder(595, 842, pageNumber).create())
            val canvas = page.canvas
            var y = 40f
            if (pageNumber == 1) {
                canvas.drawText(title, 40f, y, titlePaint)
                y += 28f
            }
            while (index < lines.size && y < 800f) {
                canvas.drawText(lines[index], 40f, y, paint)
                y += 16f
                index++
            }
            doc.finishPage(page)
            pageNumber++
        }
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
    }
}

/**
 * Break one line at spaces so that every part [fits]. Reports list trouble codes
 * on one line, so cutting it at the page edge would drop codes without a trace.
 */
internal fun wrapLine(line: String, fits: (String) -> Boolean): List<String> {
    if (fits(line)) return listOf(line)
    val out = mutableListOf<String>()
    var current = ""
    for (word in line.split(' ')) {
        val joined = if (current.isEmpty()) word else "$current $word"
        if (fits(joined)) {
            current = joined
            continue
        }
        if (current.isNotBlank()) out += current
        current = "  $word"
        // One word wider than the page, such as a file name: break it anywhere.
        while (!fits(current) && current.length > 1) {
            var end = current.length - 1
            while (end > 1 && !fits(current.substring(0, end))) end--
            out += current.substring(0, end)
            current = current.substring(end)
        }
    }
    if (current.isNotBlank()) out += current
    return out
}
