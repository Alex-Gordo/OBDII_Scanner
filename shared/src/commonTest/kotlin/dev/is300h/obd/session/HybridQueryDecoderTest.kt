package dev.is300h.obd.session

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.vehicle.HybridDecoderKind
import dev.is300h.obd.vehicle.HybridQuery
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HybridQueryDecoderTest {
    private val style = VehicleProfiles.IS_300H_2019.blockStyle

    private fun decode(kind: HybridDecoderKind, id: String, reply: String): HybridSnapshot =
        HybridQueryDecoder.decode(HybridQuery(id, "7E2", "7EA", id, kind), Hex.parseBytes(reply), style)

    @Test
    fun aReplyToAnotherRequestIsNeverReportedAsOk() {
        for (kind in HybridDecoderKind.entries) {
            val snap = decode(kind, "X", "7F2112")
            assertTrue(snap.pidStatus.values.none { it.startsWith("ok") }, "$kind: ${snap.pidStatus}")
            assertEquals(HybridSnapshot(pidStatus = snap.pidStatus, notes = snap.notes), snap, "$kind")
        }
    }

    @Test
    fun eachMotorFillsItsOwnFields() {
        val mg1 = decode(HybridDecoderKind.MODE21_2161_MG1, "2161", "616150000083E8")
        assertEquals(1000.0, mg1.mg1Rpm)
        assertEquals(40.0, mg1.mg1TempC)
        assertEquals(null, mg1.mg2Rpm)
        val mg2 = decode(HybridDecoderKind.MODE21_2162_MG2, "2162", "616250000083E8")
        assertEquals(1000.0, mg2.mg2Rpm)
        assertEquals(null, mg2.mg1Rpm)
        assertEquals(mapOf("2162" to "ok"), mg2.pidStatus)
    }

    @Test
    fun coolantIsReadFromBothRequestStyles() {
        val mode21 = decode(HybridDecoderKind.MODE21_2175_INV_COOLANT, "2175", "617500000058")
        val mode22 = decode(HybridDecoderKind.MODE22_10B2_COOLANT, "2210B2", "6210B258")
        assertEquals(48.0, mode21.inverterCoolantC)
        assertEquals(48.0, mode22.inverterCoolantC)
    }
}
