package dev.is300h.obd.report

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId

class ReportTimeTest {
    @Test
    fun showsTheTimeOnThePhonesClock() {
        assertEquals("2026-12-28 07:05", reportTime(1_798_434_300_000, ZoneId.of("Asia/Jerusalem")))
        assertEquals("2026-12-28 05:05", reportTime(1_798_434_300_000, ZoneId.of("UTC")))
    }
}
