package dev.is300h.obd.logging

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import java.io.File

/** Writes CSV rows from [CsvFormatter] into app storage and shares the file. */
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

    fun shareIntent(target: File): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
