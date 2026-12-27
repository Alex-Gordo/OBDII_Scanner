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

    @Test
    fun rangeScanComparesEachPidOnlyWithItself() {
        val explorer = PidExplorer()
        explorer.record(1, "7E2", "2181", "7EA0461811111")
        explorer.record(2, "7E2", "2182", "7EA0461822222")
        assertTrue(explorer.changingBytes().isEmpty())
        explorer.record(3, "7E2", "2181", "7EA0461811199")
        assertEquals(listOf(ByteChange(3, 0x11, 0x99)), explorer.changingBytes())
        explorer.record(4, "7E2", "2182", "7EA0461822222")
        assertTrue(explorer.changingBytes().isEmpty())
    }

    @Test
    fun adapterTextIsNotComparedAsBytes() {
        val explorer = PidExplorer()
        explorer.record(1, "7E2", "2181", "7EA0461811111")
        explorer.record(2, "7E2", "2181", "NO DATA")
        assertTrue(explorer.changingBytes().isEmpty())
    }

    @Test
    fun sampleListKeepsOnlyTheNewest() {
        val explorer = PidExplorer(maxSamples = 3)
        repeat(5) { explorer.record(it.toLong(), "7E2", "2181", "7EA0461811111") }
        assertEquals(listOf(2L, 3L, 4L), explorer.recorded.map { it.timestampMs })
    }

    @Test
    fun replyAddressFollowsTheRequestAddress() {
        val explorer = PidExplorer()
        assertEquals(ExplorerTarget.Ecu("7E2", "7EA"), explorer.target("7e2"))
        assertEquals(ExplorerTarget.Ecu("747", "74F"), explorer.target(" 747 "))
        assertEquals(ExplorerTarget.Everyone, explorer.target("7DF"))
        for (header in listOf("7F8", "7FF", "750", "748", "123", "18DB33F1")) {
            assertTrue(explorer.target(header) is ExplorerTarget.Rejected, header)
        }
        assertTrue((explorer.target("748") as ExplorerTarget.Rejected).reason.contains("750"))
    }
}
