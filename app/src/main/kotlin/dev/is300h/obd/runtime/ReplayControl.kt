package dev.is300h.obd.runtime

import android.net.Uri
import dev.is300h.obd.cartest.CarRecording
import dev.is300h.obd.connection.ReplayTransport
import java.io.ByteArrayOutputStream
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
                withContext(Dispatchers.IO) { CarRecording.parse(source().use(::text)) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                return@launch show("The file could not be opened: ${error.message}")
            }
            if (recording == null) show("This file is not a recording of “Test my car”, or it holds no answers.") else play(ReplayTransport(recording, core.now))
        }
    }

    /** Any file can be picked, also a film. */
    private fun text(input: InputStream): String {
        val bytes = readUpTo(input, MAX_BYTES + 1)
        if (bytes.size > MAX_BYTES) throw IOException("it is too large")
        return bytes.decodeToString()
    }

    private fun readUpTo(input: InputStream, most: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < most) {
            val read = input.read(buffer, 0, minOf(buffer.size, most - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun show(status: String) = core.state.update { it.copy(status = status) }

    private companion object {
        /** Two hours, the longest recording, stay well below this. */
        const val MAX_BYTES = 32 * 1024 * 1024
    }
}
