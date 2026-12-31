package dev.is300h.obd.backup

/**
 * Everything worth keeping in one text file: the settings, and the saved lists as the CSV lines they are stored in.
 *
 * The layout is a title, then sections. A section starts with its name in brackets. The last line says that nothing is missing.
 */
data class BackupFile(
    /** Null is a setting that was never changed. */
    val settings: Map<String, String?>,
    val lists: Map<String, List<String>>,
    /** False when the file was cut off, for example by a download that broke. */
    val complete: Boolean = true,
) {
    fun text(createdMs: Long): String = buildString {
        appendLine("$TITLE $VERSION")
        appendLine("created_ms,$createdMs")
        appendLine("[$SETTINGS]")
        settings.forEach { (key, value) -> appendLine(if (value == null) key else "$key=${escape(value)}") }
        lists.forEach { (name, lines) ->
            appendLine("[$name]")
            lines.forEach(::appendLine)
        }
        appendLine(END)
    }

    companion object {
        private const val TITLE = "OBDII Scanner backup"
        private const val VERSION = 1
        private const val SETTINGS = "settings"
        private const val END = "[end]"

        /** Null when [text] is something else. Throws for a file from a newer version of the app. */
        fun parse(text: String): BackupFile? {
            // A mail program or an editor can add a mark at the start.
            val lines = text.removePrefix("\uFEFF").lines()
            val title = lines.first().trim()
            if (!title.startsWith("$TITLE ")) return null
            val version = title.removePrefix("$TITLE ").toIntOrNull() ?: return null
            if (version > VERSION) throw NewerBackupException()
            val end = lines.indexOfLast { it.trim() == END }
            val sections = mutableMapOf<String, MutableList<String>>()
            var section = mutableListOf<String>()
            // The last line of a file that was cut off may be half a line, which can look like a whole one.
            for (line in lines.subList(1, if (end >= 0) end else lines.lastIndex)) {
                if (line.startsWith("[") && line.endsWith("]") && ',' !in line) {
                    section = sections.getOrPut(line.substring(1, line.lastIndex), ::mutableListOf)
                } else if (line.isNotBlank()) {
                    section += line
                }
            }
            val settings = sections.remove(SETTINGS).orEmpty().associate { line ->
                line.substringBefore('=') to if ('=' in line) unescape(line.substringAfter('=')) else null
            }
            return BackupFile(settings, sections, complete = end >= 0)
        }

        private fun escape(value: String) = value.replace("\\", "\\\\").replace("\n", "\\n").replace("\r", "\\r")

        private fun unescape(value: String) = Regex("""\\(.)""").replace(value) {
            when (val c = it.groupValues[1]) {
                "n" -> "\n"
                "r" -> "\r"
                else -> c
            }
        }
    }
}

class NewerBackupException : Exception("it comes from a newer version of this app. Update the app first")
