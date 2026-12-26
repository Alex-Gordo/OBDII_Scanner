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
        val lines = (listOf(title, "") + body.lines())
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
                canvas.drawText(lines[index].take(95), 40f, y, paint)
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
