package dev.is300h.obd.store

import android.content.Context
import dev.is300h.obd.vehicle.VehicleProfiles
import java.io.File

/** A recording of "Test my car" on this phone. */
data class SavedCarTest(val file: File, val startedMs: Long, val carName: String, val demo: Boolean) {
    val sizeKb: Long = (file.length() + 1023) / 1024
}

/** The recordings. The file name says which car and when, so a recording survives when Android ends the app. */
internal class CarTestFiles(context: Context) {
    private val dir = File(context.filesDir, "logs")

    fun create(profileId: String, startedMs: Long, demo: Boolean): File {
        dir.mkdirs()
        return File(dir, "$PREFIX${startedMs}_$profileId${if (demo) DEMO else ""}.txt")
    }

    /** The newest first. */
    fun saved(): List<SavedCarTest> = dir.listFiles().orEmpty().mapNotNull(::read).sortedByDescending { it.startedMs }.take(SHOWN)

    private fun read(file: File): SavedCarTest? {
        if (!file.name.startsWith(PREFIX)) return null
        val parts = file.nameWithoutExtension.removePrefix(PREFIX)
        val startedMs = parts.substringBefore('_').toLongOrNull() ?: return null
        val profileId = parts.substringAfter('_').removeSuffix(DEMO)
        return SavedCarTest(file, startedMs, VehicleProfiles.byId(profileId).displayName, parts.endsWith(DEMO))
    }

    private companion object {
        const val PREFIX = "car_test_"
        const val DEMO = "_demo"
        const val SHOWN = 5
    }
}
