package dev.is300h.obd.runtime

import android.content.Intent
import androidx.core.content.FileProvider
import dev.is300h.obd.logging.AndroidCsvLogger
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import java.io.File
import kotlinx.coroutines.flow.update

/** The CSV log of a session, and sharing of files the app wrote. */
internal class SessionLog(core: RuntimeCore) {
    private val context = core.context
    private val _state = core.state
    private val logger = AndroidCsvLogger(context)

    val isLogging: Boolean get() = logger.isLogging

    fun append(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot) {
        if (logger.isLogging) logger.append(_state.value.profile.id, live, hybrid)
    }

    /** The connection ended. */
    fun close() {
        logger.stop()
    }

    fun startLogging() {
        val file = logger.start(_state.value.profile.id)
        _state.update { it.copy(logging = true, lastLog = file, lastLogMime = "text/csv", status = "Logging to ${file.name}") }
    }

    fun stopLogging() {
        val file = logger.stop()
        _state.update { it.copy(logging = false, lastLog = file, lastLogMime = "text/csv", status = "Log saved") }
    }

    fun shareFile(file: File, mime: String): Intent {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        return Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun shareLogIntent(): Intent? = _state.value.lastLog?.let { shareFile(it, _state.value.lastLogMime) }
}
