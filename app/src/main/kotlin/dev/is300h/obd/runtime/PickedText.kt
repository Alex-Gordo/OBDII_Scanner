package dev.is300h.obd.runtime

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

/** Reads and closes a file that the user picked. That can be any file, also a film, so it stops after [most] bytes. */
internal fun InputStream.readText(most: Int): String = use { input ->
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    while (out.size() <= most) {
        val read = input.read(buffer, 0, minOf(buffer.size, most + 1 - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    if (out.size() > most) throw IOException("it is too large")
    out.toByteArray().decodeToString()
}
