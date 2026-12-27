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

    // Mode 03 reply with 4 codes: 43 04, then P0A80 P0420 P0301 P0171.
    private val first = "7E8100A43040A800420"
    private val second = "7E82103010171"

    private fun stored(raw: String) = DtcDecoder.decodeFromRaw(raw, DtcDecoder.Kind.STORED, "test")

    @Test
    fun completeReplyListsEveryCode() {
        val read = stored("$first\r$second\r>")
        assertEquals(listOf("P0A80", "P0420", "P0301", "P0171"), read.codes.map { it.code })
        assertTrue(read.complete)
    }

    @Test
    fun replyCutAfterTheFirstFrameIsIncomplete() {
        val read = stored("$first\r>")
        assertEquals(listOf("P0A80", "P0420"), read.codes.map { it.code })
        assertFalse(read.complete)
    }

    @Test
    fun replyCutAfterALaterFrameDoesNotInventCodes() {
        // 6 codes need 14 bytes. After two frames 13 have arrived, an odd/even flip versus the full reply.
        val read = stored("7E8100E43060A800420\r7E82103010171030203\r>")
        assertEquals(listOf("P0A80", "P0420", "P0301", "P0171", "P0302"), read.codes.map { it.code })
        assertFalse(read.complete)
    }

    @Test
    fun lostFirstFrameAndAdapterErrorsAreIncomplete() {
        assertFalse(stored("$second\r>").complete)
        assertFalse(stored("BUFFER FULL\r>").complete)
        assertFalse(stored("CAN ERROR\r>").complete)
    }

    @Test
    fun cutReplyWithoutCanIdsShowsNoGuessedCodes() {
        val read = stored("00A\r0: 43 04 0A 80 04 20\r2: 01 71\r>")
        assertTrue(read.codes.isEmpty())
        assertFalse(read.complete)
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

    @Test
    fun codesAfterResponsePendingAreReadAndAMissingReplyIsIncomplete() {
        val answered = DtcDecoder.decodeFromRaw("7E8037F0378\r7E80443010420\r>", DtcDecoder.Kind.STORED, "test")
        assertEquals(listOf("P0420"), answered.codes.map { it.code })
        assertTrue(answered.complete)

        val silent = DtcDecoder.decodeFromRaw("7E8037F0378\r>", DtcDecoder.Kind.STORED, "test")
        assertTrue(silent.codes.isEmpty())
        assertFalse(silent.complete)
    }
}
