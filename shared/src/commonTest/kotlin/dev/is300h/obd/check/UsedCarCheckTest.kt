package dev.is300h.obd.check

import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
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
        val text = report.toText()
        assertTrue(text.contains("P0A80"))
        assertTrue(text.contains("120 km"))
        assertTrue(text.contains("not cleared"))
    }
}
