package dev.is300h.obd.backup

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BackupFileTest {
    private val backup = BackupFile(
        settings = mapOf("profile" to "is300h_2019", "audio_cal" to "20 = -1,5\r\n40\\n 0\n[end]\n", "empty" to "", "autostart" to null),
        lists = mapOf("trips" to listOf("trip_1,a,1,2", "trip_2,b,3,4"), "health" to emptyList()),
    )

    @Test
    fun aFileReadsBackAsItWasWritten() {
        assertEquals(backup, BackupFile.parse(backup.text(5)))
    }

    @Test
    fun aFileThatWentThroughWindowsOrAMailStillReads() {
        assertEquals(backup, BackupFile.parse("\uFEFF" + backup.text(5).replace("\n", "\r\n") + "\r\n\r\n"))
    }

    @Test
    fun aCutOffFileSaysSoAndLosesItsHalfLine() {
        val text = backup.text(5)
        val cut = BackupFile.parse(text.substring(0, text.indexOf("trip_2") + 9))!!
        assertFalse(cut.complete)
        assertEquals(listOf("trip_1,a,1,2"), cut.lists["trips"])
        assertTrue(BackupFile.parse(text)!!.complete)
    }

    @Test
    fun anotherFileIsRefused() {
        for (text in listOf("", "Buy milk", "id,profile\ntrip_1,a", "OBDII Scanner backup x")) assertNull(BackupFile.parse(text), text)
    }

    @Test
    fun aNewerFileIsNotGuessedAt() {
        assertFailsWith<NewerBackupException> { BackupFile.parse("OBDII Scanner backup 2\n[end]") }
    }
}
