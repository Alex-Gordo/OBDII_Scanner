package dev.is300h.obd.runtime

import android.net.Uri
import dev.is300h.obd.backup.BackupFile
import dev.is300h.obd.ui.canRestore
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Saves trips, tests, and settings to a file of the user, which stays when the app is uninstalled, and reads it back. */
internal class BackupControl(
    private val core: RuntimeCore,
    private val engine: EngineSoundSettings,
    private val cabin: CabinAudioControl,
) {
    private val files = core.context.contentResolver
    private val backup = core.store.backup

    fun save(target: Uri) = run("The backup could not be saved") {
        val content = backup.read()
        val text = content.text(core.now())
        withContext(Dispatchers.IO) {
            // "t" empties a file that is written over. Otherwise the end of a longer one would stay.
            val out = files.openOutputStream(target, "wt") ?: throw IOException("the place cannot be written to")
            out.use { it.write(text.encodeToByteArray()) }
        }
        note("Backup saved: ${(backup.contents(content) + "your settings").inWords()}.")
    }

    fun restore(source: Uri) = run("The backup could not be restored") {
        val content = withContext(Dispatchers.IO) {
            val input = files.openInputStream(source) ?: throw IOException("the file is gone")
            BackupFile.parse(input.readText(MAX_BYTES))
        } ?: return@run note("This file is not a backup of this app.")
        // An adapter may have connected while the file was read, and a trip may be running.
        if (!core.state.value.canRestore) return@run note("Nothing was restored. Disconnect the adapter first.")
        val added = backup.restore(content)
        core.state.update { it.withSaved(core.store) }
        engine.reload()
        cabin.setAudioStage(core.state.value.audioStage)
        val what = if (added.isEmpty()) "Your settings are restored. All trips and tests in this file were already here." else "Restored ${(added + "your settings").inWords()}."
        note(if (content.complete) what else "$what The end of the file is missing, so there may have been more.")
    }

    private fun run(failure: String, work: suspend () -> Unit) {
        note("Working…")
        core.scope.launch {
            try {
                work()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                note("$failure: ${error.message}.")
            }
        }
    }

    private fun note(text: String) = core.state.update { it.copy(backupNote = text) }

    private fun List<String>.inWords() = if (size == 1) single() else dropLast(1).joinToString(", ") + " and " + last()

    private companion object {
        /** Decades of trips. */
        const val MAX_BYTES = 32 * 1024 * 1024
    }
}
