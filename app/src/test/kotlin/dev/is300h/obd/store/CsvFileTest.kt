package dev.is300h.obd.store

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CsvFileTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun theHeaderIsWrittenOnceAndBadLinesAreSkipped() {
        val file = File(folder.root, "numbers.csv")
        val numbers = CsvFile<Int>(file, { "number" }, { "$it" }, { it.toIntOrNull() })
        assertEquals(emptyList<Int>(), numbers.load())
        numbers.append(1)
        file.appendText("broken\n")
        numbers.append(2)
        assertEquals("number\n1\nbroken\n2\n", file.readText())
        assertEquals(listOf(1, 2), numbers.load())
    }
}
