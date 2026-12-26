package dev.is300h.obd.explorer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PidExplorerTest {
    @Test
    fun allowsReadsAndBlocksWrites() {
        val explorer = PidExplorer()
        assertTrue(explorer.validate("2181").allowed)
        assertTrue(explorer.validate("010C").allowed)
        assertTrue(explorer.validate("221F5B").allowed)
        assertFalse(explorer.validate("04").allowed)
        assertFalse(explorer.validate("14FFFFFF").allowed)
        assertFalse(explorer.validate("2E1234").allowed)
        assertFalse(explorer.validate("2701").allowed)
        assertFalse(explorer.validate("3101").allowed)
        assertFalse(explorer.validate("1003").allowed)
        assertTrue(explorer.validate("2E1234").reason!!.contains("Blocked") || explorer.validate("2E1234").reason!!.contains("blocked"))
    }

    @Test
    fun highlightsChangingBytesAndExports() {
        val explorer = PidExplorer()
        explorer.record(1, "7E2", "2181", "7EA0461812E142E10")
        explorer.record(2, "7E2", "2181", "7EA0461812E182E10")
        explorer.annotateLast("pressed brake")
        val changes = explorer.changingBytes()
        assertTrue(changes.isNotEmpty())
        val csv = explorer.exportCsv()
        assertTrue(csv.contains("pressed brake"))
        assertEquals(listOf("2180", "2181"), mode21Range(0x80, 0x81))
    }
}
