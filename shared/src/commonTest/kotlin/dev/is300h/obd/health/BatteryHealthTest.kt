package dev.is300h.obd.health

import dev.is300h.obd.pid.HybridSnapshot
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BatteryHealthTest {
    @Test
    fun healthyPackScoresHigh() {
        val (score, _) = HealthScore.compute(
            restDeltaV = 0.05,
            loadDeltaV = 0.08,
            restMeanV = 14.4,
            loadMeanV = 13.9,
            maxTempC = 32.0,
        )
        assertTrue(score!! >= 80)
    }

    @Test
    fun largeLoadDeltaLowersScore() {
        val (healthy, _) = HealthScore.compute(0.05, 0.08, 14.4, 13.9, 30.0)
        val (weak, _) = HealthScore.compute(0.40, 1.20, 14.4, 13.0, 48.0)
        assertTrue(weak!! < healthy!!)
    }

    @Test
    fun sessionBuildsReportFromPhases() {
        val session = BatteryHealthSession()
        session.start()
        session.record(1, HybridSnapshot(blockVolts = listOf(14.4, 14.4), minBlockV = 14.4, maxBlockV = 14.4, deltaBlockV = 0.0))
        session.advance()
        session.record(2, HybridSnapshot(blockVolts = listOf(13.8, 14.1), minBlockV = 13.8, maxBlockV = 14.1, deltaBlockV = 0.3, packCurrentA = 60.0))
        session.advance()
        session.record(3, HybridSnapshot(blockVolts = listOf(14.3, 14.4), minBlockV = 14.3, maxBlockV = 14.4, deltaBlockV = 0.1))
        session.advance()
        val report = session.buildReport("r1", 4, "is300h_2019")
        assertEquals(0.3, report.loadDeltaV)
        val decoded = HealthReportCodec.decode(HealthReportCodec.encode(report))
        assertEquals(report.score, decoded!!.score)
        assertEquals("is300h_2019", decoded.profileId)
        val cert = HealthCertificate.text(report, "Lexus IS 300h (2019)", "2026-12-28 07:05")!!
        assertTrue(cert.contains("battery test certificate"))
        assertTrue(cert.contains("Score:"))
    }

    private val rest = HybridSnapshot(blockVolts = listOf(14.4, 14.4), minBlockV = 14.4, maxBlockV = 14.4, deltaBlockV = 0.0)
    private val load = HybridSnapshot(blockVolts = listOf(13.8, 14.1), minBlockV = 13.8, maxBlockV = 14.1, deltaBlockV = 0.3, packCurrentA = 60.0)

    private fun report(atRest: HybridSnapshot, underLoad: HybridSnapshot, demo: Boolean = false): BatteryHealthReport {
        val session = BatteryHealthSession()
        session.start()
        session.record(1, atRest)
        session.advance()
        session.record(2, underLoad)
        session.advance()
        session.advance()
        return session.buildReport("r", 3, "is300h_2019", demo)
    }

    @Test
    fun missingReadingsOrNoLoadGiveNoScoreAndNoCertificate() {
        val silent = HybridSnapshot()
        for (report in listOf(report(silent, silent), report(rest, silent), report(silent, load), report(rest, load.copy(packCurrentA = 3.0)), report(rest, load.copy(packCurrentA = -60.0)))) {
            assertNull(report.score)
            assertTrue(HealthScore.NOT_ENOUGH_DATA in report.notes)
            assertNull(HealthCertificate.text(report, "IS 300h", "2026-12-28 07:05"))
            assertTrue(HealthReportCodec.compare(report, report).contains("Score delta: —"))
        }
        assertNotNull(report(rest, load).score)
    }

    @Test
    fun oldReportsSavedWithoutReadingsLoseTheirScore() {
        assertNull(HealthReportCodec.decode("r,1,is300h_2019,75,,,,,,,,,,note")!!.score)
        assertEquals(90, HealthReportCodec.decode("r,1,is300h_2019,90,14,14.1,0.1,13,13.2,0.2,,,,note")!!.score)
    }

    @Test
    fun demoCertificateSaysSo() {
        assertTrue(HealthCertificate.text(report(rest, load, demo = true), "IS 300h", "2026-12-28 07:05")!!.contains("DEMO"))
        assertFalse(HealthCertificate.text(report(rest, load), "IS 300h", "2026-12-28 07:05")!!.contains("DEMO"))
    }

    @Test
    fun cancelDropsTheReadings() {
        val session = BatteryHealthSession()
        session.start()
        session.record(1, rest)
        session.cancel()
        assertEquals(HealthPhase.IDLE, session.phase)
        assertTrue(session.recorded.isEmpty())
    }
}
