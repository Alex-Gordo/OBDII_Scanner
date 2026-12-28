package dev.is300h.obd.selftest

import kotlin.test.Test
import kotlin.test.assertEquals

/** "No misfires" is only said when every count is there and zero. */
class MisfireHeadlineTest {
    private val passed = MonitorResult(0x21, 0xA9, 0x20, 420, 256, 0xFFFF)

    private fun counts(monitor: Int, thisDrive: Int, max: Int = 0xFFFF, average: Int = 0) =
        listOf(MonitorResult(monitor, 0x0B, 0x24, average, 0, max), MonitorResult(monitor, 0x0C, 0x24, thisDrive, 0, max))

    private fun report(vararg misfires: List<MonitorResult>, unread: List<Int> = emptyList()) =
        SelfTestReport(0L, "IS 300h", misfires.toList().flatten() + passed, unread = unread)

    private val quiet = (0xA2..0xA5).flatMap { counts(it, 0) }

    @Test
    fun aTotalAloneIsShown() {
        val report = report(counts(0xA1, 250, max = 100))
        assertEquals("More misfires than the car allows: all cylinders.", report.headline)
        assertEquals(listOf(MisfireCount(null, 250, 0, overLimit = true)), report.misfires)
        assertEquals("Misfires were counted: all cylinders.", report(counts(0xA1, 20)).headline)
    }

    @Test
    fun randomMisfiresShowInTheTotalOnly() {
        assertEquals("More misfires than the car allows: all cylinders.", report(quiet, counts(0xA1, 250, max = 100)).headline)
        assertEquals("Misfires were counted: all cylinders.", report(quiet, counts(0xA1, 20)).headline)
        assertEquals("Misfires were counted: cylinder 2.", report(counts(0xA2, 0), counts(0xA3, 4), counts(0xA1, 4)).headline)
    }

    @Test
    fun anEmptyResultIsNoCount() {
        val report = report((0xA2..0xA5).flatMap { counts(it, 0, max = 0) })
        assertEquals("Every finished self-test passed. The car gave no misfire counts.", report.headline)
        assertEquals(MisfireCount(1, null, null), report.misfires.first())
        assertEquals("Every finished self-test passed. Some misfire counts are missing.", report(quiet, counts(0xA6, 0, max = 0)).headline)
        assertEquals("Misfires were counted: cylinder 1.", report(counts(0xA2, 5, max = 0)).headline, "a count without a limit")
    }

    @Test
    fun anUnreadCylinderIsMissing() {
        val others = listOf(0xA2, 0xA3, 0xA5).flatMap { counts(it, 0) }
        assertEquals("Every finished self-test passed. Some misfire counts are missing.", report(others, unread = listOf(0xA4)).headline)
        val known = listOf(0xA2, 0xA3).flatMap { counts(it, 0) } + counts(0xA5, 2)
        assertEquals("Misfires were counted: cylinder 4. Some misfire counts are missing.", report(known, unread = listOf(0xA4)).headline)
        assertEquals("Some self-tests could not be read. The other finished ones passed. No misfires were counted.", report(quiet, unread = listOf(0x31)).headline)
    }

    @Test
    fun aCountOverTheLimitReadsWorse() {
        val report = report(counts(0xA2, 1), counts(0xA3, 0), counts(0xA4, 300, max = 100))
        assertEquals("More misfires than the car allows: cylinder 3. Misfires were counted: cylinder 1.", report.headline)
        assertEquals(listOf(false, false, true), report.misfires.map { it.overLimit })
    }

    @Test
    fun theMakersOwnMisfireTestIsAnOrdinaryTest() {
        val report = report(quiet, listOf(MonitorResult(0xA1, 0x80, 0x24, 250, 0, 100)))
        assertEquals("Outside the car's own limits: Misfires, all cylinders.", report.headline)
        assertEquals(4, report.misfires.size)
    }
}
