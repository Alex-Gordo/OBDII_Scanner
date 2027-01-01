package dev.is300h.obd.logging

import android.content.Context
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import java.io.File

/** Writes CSV rows from [CsvFormatter] into app storage. */
class AndroidCsvLogger(private val context: Context) {
    private var file: File? = null
    var isLogging: Boolean = false
        private set

    fun start(profileId: String): File {
        val dir = File(context.filesDir, "logs").apply { mkdirs() }
        val out = File(dir, "session_${profileId}_${System.currentTimeMillis()}.csv")
        out.writeText(CsvFormatter.header() + "\n")
        file = out
        isLogging = true
        return out
    }

    fun append(
        profileId: String,
        live: Mode01Decoder.LiveSample,
        hybrid: HybridSnapshot,
    ) {
        val out = file ?: return
        if (!isLogging) return
        out.appendText(
            CsvFormatter.row(System.currentTimeMillis(), profileId, live, hybrid) + "\n",
        )
    }

    fun stop(): File? {
        isLogging = false
        return file
    }
}
