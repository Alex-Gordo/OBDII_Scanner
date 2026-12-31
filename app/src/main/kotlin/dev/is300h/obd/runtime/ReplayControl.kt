package dev.is300h.obd.runtime

import android.net.Uri
import dev.is300h.obd.cartest.CarRecording
import dev.is300h.obd.connection.ReplayTransport
import java.io.File
import java.io.IOException
import java.io.InputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Opens a file of "Test my car" and plays it back in the app. */
internal class ReplayControl(private val core: RuntimeCore, private val play: (ReplayTransport) -> Unit) {
    private var job: Job? = null

    fun start(file: File) = open { file.inputStream() }

    /** A file from elsewhere, such as a recording from another phone. */
    fun start(uri: Uri) = open { core.context.contentResolver.openInputStream(uri) ?: throw IOException("The file is gone") }

    /** The user chose another connection, or none, while the file was still being read. */
    fun cancel() {
        job?.cancel()
        job = null
    }

    private fun open(source: () -> InputStream) {
        cancel()
        show("Opening the recording…")
        job = core.scope.launch {
            val recording = try {
                withContext(Dispatchers.IO) { CarRecording.parse(source().readText(MAX_BYTES)) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                return@launch show("The file could not be opened: ${error.message}")
            }
            if (recording == null) show("This file is not a recording of “Test my car”, or it holds no answers.") else play(ReplayTransport(recording, core.now))
        }
    }

    private fun show(status: String) = core.state.update { it.copy(status = status) }

    private companion object {
        /** Two hours, the longest recording, stay well below this. */
        const val MAX_BYTES = 32 * 1024 * 1024
    }
}
