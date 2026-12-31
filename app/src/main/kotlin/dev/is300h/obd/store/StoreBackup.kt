package dev.is300h.obd.store

import dev.is300h.obd.backup.BackupFile

/** A saved list that goes into a backup file. [one] and [many] name its items on screen. */
internal class BackupList<T : Any>(
    val name: String,
    val one: String,
    val many: String,
    private val file: CsvFile<T>,
    private val time: (T) -> Long,
    private val id: (T) -> Any,
) {
    fun lines(): List<String> = file.lines()
    fun add(lines: List<String>): Int = file.merge(lines, time, id)
}

/** Copies the settings and the saved lists to a backup, and back. */
internal class StoreBackup(private val settings: SettingsBackup, private val lists: List<BackupList<*>>) {
    fun read() = BackupFile(settings.read(), lists.associate { it.name to it.lines() })

    /** Adds what is missing here and deletes nothing. Returns what was added, in words. */
    fun restore(backup: BackupFile): List<String> {
        val added = lists.map { it to it.add(backup.lists[it.name].orEmpty()) }
        settings.write(backup.settings)
        return added.filter { it.second > 0 }.map { (list, count) -> "$count ${if (count == 1) list.one else list.many}" }
    }

    /** How many items [backup] holds, in words. */
    fun contents(backup: BackupFile): List<String> = lists.mapNotNull {
        val count = backup.lists[it.name].orEmpty().size
        if (count == 0) null else "$count ${if (count == 1) it.one else it.many}"
    }
}
