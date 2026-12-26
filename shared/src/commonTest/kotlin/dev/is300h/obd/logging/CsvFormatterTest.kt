package dev.is300h.obd.logging

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.test.Test
import kotlin.test.assertTrue

class CsvFormatterTest {
    @Test
    fun headerAndRowHaveMatchingColumns() {
        val header = CsvFormatter.header(4)
        val row = CsvFormatter.row(
            timestampMs = 1L,
            profileId = "is300h_2019",
            live = Mode01Decoder.LiveSample(rpm = 800.0, speedKmh = 0),
            hybrid = HybridSnapshot(blockVolts = listOf(14.4, 14.3), socPercent = 55.0),
            maxBlocks = 4,
        )
        assertTrue(header.startsWith("timestamp_ms,profile,rpm"))
        assertTrue(row.startsWith("1,is300h_2019,800"))
        assertTrue(header.split(',').size == row.split(',').size)
    }
}
