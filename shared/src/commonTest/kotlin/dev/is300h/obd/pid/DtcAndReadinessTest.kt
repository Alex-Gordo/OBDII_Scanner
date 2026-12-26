package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DtcAndReadinessTest {
    @Test
    fun decodesP0A80() {
        assertEquals("P0A80", DtcDecoder.decodePair(0x0A, 0x80))
    }

    @Test
    fun decodesMode03Payload() {
        val dtcs = DtcDecoder.decodePayload(
            byteArrayOf(0x43, 0x0A, 0x80.toByte(), 0x00, 0x00),
            DtcDecoder.Kind.STORED,
            "test",
        )
        assertEquals(listOf("P0A80"), dtcs.map { it.code })
    }

    @Test
    fun readinessMilOffAndCatalystSupported() {
        val status = ReadinessDecoder.decode(
            byteArrayOf(0x41, 0x01, 0x00, 0x07, 0xE5.toByte(), 0x00),
        )!!
        assertFalse(status.milOn)
        assertEquals(0, status.dtcCount)
        assertTrue(status.monitors.any { it.name == "Catalyst" && it.supported && it.complete })
    }

    @Test
    fun mafAndFuelRate() {
        assertEquals(18.0, Mode01Decoder.decode(0x10, byteArrayOf(0x41, 0x10, 0x07, 0x08)))
        assertEquals(2.0, Mode01Decoder.decode(0x5E, byteArrayOf(0x41, 0x5E, 0x00, 0x28)))
        assertEquals(1234.0, Mode01Decoder.decode(0x31, byteArrayOf(0x41, 0x31, 0x04, 0xD2.toByte())))
    }
}
