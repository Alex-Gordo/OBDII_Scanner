package dev.is300h.obd.store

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
}
