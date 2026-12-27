package dev.is300h.obd.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WrapLineTest {
    private fun wrap(line: String, width: Int) = wrapLine(line) { it.length <= width }

    @Test
    fun aLongCodeListKeepsEveryCode() {
        val codes = List(30) { "P%04d".format(it) }
        val lines = wrap("Stored DTCs: " + codes.joinToString(), 60)
        assertTrue(lines.size > 1)
        assertTrue(lines.all { it.length <= 60 })
        val text = lines.joinToString(" ")
        assertTrue(codes.all { it in text })
    }

    @Test
    fun shortAndEmptyLinesStayAsTheyAre() {
        assertEquals(listOf("MIL: off"), wrap("MIL: off", 60))
        assertEquals(listOf(""), wrap("", 60))
    }

    @Test
    fun aWordWiderThanThePageIsBroken() {
        val lines = wrap("file " + "x".repeat(50), 20)
        assertTrue(lines.all { it.length <= 20 })
        assertEquals(50, lines.sumOf { line -> line.count { it == 'x' } })
    }
}
