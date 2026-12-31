package dev.is300h.obd.store

import android.util.AtomicFile
import java.io.File

/** A list saved as one CSV line per item, under a header line. Lines that cannot be read are skipped. */
internal class CsvFile<T : Any>(
    private val file: File,
    private val header: () -> String,
    private val encode: (T) -> String,
    private val decode: (String) -> T?,
) {
    fun append(item: T) {
        if (!file.exists()) file.writeText(header() + "\n")
        file.appendText(encode(item) + "\n")
    }

    fun load(): List<T> {
        if (!file.exists()) return emptyList()
        return file.readLines().drop(1).mapNotNull { decode(it) }
    }

    /** The items as they are saved, without the header. */
    fun lines(): List<String> = if (file.exists()) file.readLines().drop(1).filter { it.isNotBlank() } else emptyList()

    /**
     * Adds the items of [lines] that are not here yet, in order of [time], and returns how many. Lines that cannot be
     * read are left out. The file is replaced in one step, so a full disk or a crash leaves the old one.
     */
    fun merge(lines: List<String>, time: (T) -> Long, id: (T) -> Any): Int {
        val saved = lines()
        val known = saved.mapNotNullTo(mutableSetOf()) { line -> decode(line)?.let(id) }
        val added = lines.filter { line -> !holdsNoNumber(line) && decode(line)?.let { known.add(id(it)) } == true }
        if (added.isEmpty()) return 0
        val target = AtomicFile(file)
        val out = target.startWrite()
        try {
            // A line of this phone that cannot be read is kept too, at the start.
            val all = (saved + added).sortedBy { line -> decode(line)?.let(time) ?: 0 }
            out.write((listOf(header()) + all).joinToString("\n", postfix = "\n").encodeToByteArray())
            target.finishWrite(out)
        } catch (t: Throwable) {
            target.failWrite(out)
            throw t
        }
        return added.size
    }

    /** The app never saves such a value, and rounding one for the screen would stop the app at every start. */
    private fun holdsNoNumber(line: String) = line.split(',', ';', ':').any { it.toDoubleOrNull()?.isFinite() == false }
}
