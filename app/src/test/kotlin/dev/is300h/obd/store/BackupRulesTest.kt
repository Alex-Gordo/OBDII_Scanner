package dev.is300h.obd.store

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Android copies app files to the cloud or a new phone unless these rules exclude them. */
class BackupRulesTest {
    /** Read from the source, so a list that is added later is checked too. */
    private val savedLists = Regex("""File\(root, "(\w+\.csv)"\)""")
        .findAll(File("src/main/kotlin/dev/is300h/obd/store/AndroidStore.kt").readText())
        .map { it.groupValues[1] }.toSet()

    @Test
    fun everySavedListStaysOutOfBackups() {
        assertTrue("$savedLists", "battery12v.csv" in savedLists && savedLists.size >= 4)
        for ((file, section) in listOf(
            "backup_rules.xml" to "full-backup-content",
            "data_extraction_rules.xml" to "cloud-backup",
            "data_extraction_rules.xml" to "device-transfer",
        )) {
            assertEquals("$file $section", emptySet<String>(), savedLists - excluded(file, section))
        }
    }

    private fun excluded(file: String, section: String): Set<String> {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(File("src/main/res/xml/$file"))
        val rules = document.getElementsByTagName(section).item(0).childNodes
        return (0 until rules.length).map(rules::item).filter { it.nodeName == "exclude" }
            .map { it.attributes.getNamedItem("path").nodeValue }.toSet()
    }
}
