package dev.is300h.obd.pid

import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ToyotaHybridDecoderTest {
    @Test
    fun blockVoltageFormulaMatchesCommunityExample() {
        // 0x2E14 = 11796; 11796 * 79.99 / 65535 ≈ 14.397 V
        val volts = ToyotaHybridDecoder.decodeBlockVoltageWord(0x2E, 0x14)
        assertEquals(14.397, volts, 0.01)
    }

    @Test
    fun decode2181ParsesWhateverBlocksComeBack() {
        val payload = mutableListOf<Byte>(0x61, 0x81.toByte())
        repeat(16) {
            payload += 0x2E
            payload += 0x14
        }
        val snap = ToyotaHybridDecoder.decode2181(payload.toByteArray(), VehicleProfiles.IS_300H_2019.blockStyle)
        assertEquals(16, snap.blockVolts.size)
        assertEquals(14.397, snap.minBlockV!!, 0.01)
        assertEquals(0.0, snap.deltaBlockV!!, 0.001)
        assertEquals(0.0, snap.rawDeltaBlockV!!, 0.001)
    }

    @Test
    fun esStyleAcceptsThirtyTwoVoltBlocks() {
        val raw32 = (32.0 / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt()
        val payload = byteArrayOf(
            0x61, 0x81.toByte(),
            (raw32 shr 8).toByte(), (raw32 and 0xFF).toByte(),
        )
        val isSnap = ToyotaHybridDecoder.decode2181(payload, VehicleProfiles.IS_300H_2019.blockStyle)
        val esSnap = ToyotaHybridDecoder.decode2181(payload, VehicleProfiles.ES_300H_2019.blockStyle)
        assertTrue(isSnap.blockVolts.isEmpty())
        assertEquals(1, esSnap.blockVolts.size)
        assertEquals(32.0, esSnap.blockVolts[0], 0.05)
    }

    @Test
    fun decode2181StopsAtAuxAndPackInsteadOfScanningLaterWords() {
        val block = (14.4 / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt()
        val aux = ((12.6 + 40.0) * 65535.0 / 79.9).toInt()
        val pack = 2440
        val laterBlock = (14.5 / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt()
        val payload = byteArrayOf(
            0x61, 0x81.toByte(),
            (block shr 8).toByte(), (block and 0xFF).toByte(),
            (block shr 8).toByte(), (block and 0xFF).toByte(),
            (aux shr 8).toByte(), (aux and 0xFF).toByte(),
            (pack shr 8).toByte(), (pack and 0xFF).toByte(),
            (laterBlock shr 8).toByte(), (laterBlock and 0xFF).toByte(),
        )
        val snap = ToyotaHybridDecoder.decode2181(payload, VehicleProfiles.IS_300H_2019.blockStyle)
        assertEquals(2, snap.blockVolts.size)
        assertEquals(12.6, snap.auxBatteryV!!, 0.05)
        assertEquals(244.0, snap.packVoltageV!!, 0.05)
    }

    @Test
    fun decode2101RejectsEmptyAndSaturatedBytes() {
        fun payload(raw: Int): ByteArray {
            val data = ByteArray(22)
            data[21] = raw.toByte()
            return byteArrayOf(0x61, 0x01) + data
        }
        assertEquals(null, ToyotaHybridDecoder.decode2101Soc(payload(0x00)))
        assertEquals(null, ToyotaHybridDecoder.decode2101Soc(payload(0xFF)))
        assertEquals(128 * 20.0 / 51.0, ToyotaHybridDecoder.decode2101Soc(payload(128))!!, 0.01)
    }

    @Test
    fun temperatureFormula() {
        // raw chosen so c ≈ 28 C: (28+50)*65535/255.9
        val raw = ((28.0 + 50.0) * 65535.0 / 255.9).toInt()
        val payload = byteArrayOf(0x61, 0x87.toByte(), (raw shr 8).toByte(), (raw and 0xFF).toByte())
        val temps = ToyotaHybridDecoder.decode2187(payload)
        assertEquals(1, temps.size)
        assertEquals(28.0, temps[0].celsius, 0.05)
    }

    @Test
    fun mode22Soc() {
        val payload = byteArrayOf(0x62, 0x1F, 0x5B, 0x80.toByte())
        val soc = ToyotaHybridDecoder.decode221F5B(payload)
        assertEquals(128 * 100.0 / 255.0, soc!!, 0.01)
    }
}
