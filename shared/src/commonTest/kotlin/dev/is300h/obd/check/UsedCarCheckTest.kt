package dev.is300h.obd.check

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UsedCarCheckTest {
    @Test
    fun textReportIncludesMilDtcsAndReadOnlyNote() {
        val report = UsedCarCheck.build(
            nowMs = 1,
            profile = VehicleProfiles.IS_300H_2019,
            readiness = ReadinessDecoder.Status(false, 0, false, emptyList()),
            stored = listOf(DtcDecoder.Dtc("P0A80", DtcDecoder.Kind.STORED, "mode03")),
            pending = emptyList(),
            permanent = emptyList(),
            toyota = emptyList(),
            distanceKm = 120,
            hybrid = HybridSnapshot(blockVolts = listOf(14.4), minBlockV = 14.4, maxBlockV = 14.4, deltaBlockV = 0.0),
        )
        val text = report.toText("2026-12-28 07:05")
        assertTrue(text.contains("P0A80"))
        assertTrue(text.contains("120 km"))
        assertTrue(text.contains("not cleared"))
        assertFalse(text.contains("INCOMPLETE"))
    }

    @Test
    fun textReportMarksACutCodeListAsIncomplete() {
        val report = UsedCarCheck.build(
            nowMs = 1,
            profile = VehicleProfiles.IS_300H_2019,
            readiness = null,
            stored = listOf(DtcDecoder.Dtc("P0A80", DtcDecoder.Kind.STORED, "mode03")),
            pending = emptyList(),
            permanent = emptyList(),
            toyota = emptyList(),
            distanceKm = null,
            hybrid = HybridSnapshot(),
            incompleteDtcs = setOf(DtcDecoder.Kind.STORED, DtcDecoder.Kind.PENDING),
        )
        val lines = report.toText("2026-12-28 07:05").lines()
        assertTrue(lines.first { it.startsWith("Stored DTCs") }.contains("INCOMPLETE"))
        assertTrue(lines.first { it.startsWith("Stored DTCs") }.contains("P0A80"))
        assertTrue(lines.first { it.startsWith("Pending DTCs") }.contains("INCOMPLETE"))
        assertFalse(lines.first { it.startsWith("Permanent DTCs") }.contains("INCOMPLETE"))
    }

    @Test
    fun demoReportSaysSo() {
        val profile = VehicleProfiles.GENERIC
        val none = emptyList<DtcDecoder.Dtc>()
        fun text(demo: Boolean) =
            UsedCarCheck.build(1, profile, null, none, none, none, none, null, HybridSnapshot(), demo = demo).toText("2026-12-28 07:05")
        assertTrue(text(true).contains("DEMO"))
        assertTrue(!text(false).contains("DEMO"))
    }

    @Test
    fun numbersAreRoundedAndMissingOnesAreDashes() {
        val none = emptyList<DtcDecoder.Dtc>()
        val hybrid = HybridSnapshot(minBlockV = 14.339246509498741, socPercent = 57.254901960784316)
        val report = UsedCarCheck.build(1, VehicleProfiles.IS_300H_2019, null, none, none, none, none, null, hybrid)
        val text = report.toText("2026-12-28 07:05")
        assertTrue(text.contains("min=14.339 max=— "), text)
        assertTrue(text.contains("HV SOC: 57.3 %  pack — V"), text)
    }
}
