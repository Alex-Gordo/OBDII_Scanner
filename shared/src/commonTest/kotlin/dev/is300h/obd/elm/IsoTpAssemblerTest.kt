package dev.is300h.obd.elm

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class IsoTpAssemblerTest {
    @Test
    fun singleFrameWithHeaderAndPci() {
        val raw = "7E8 04 41 0C 1A F8\r>"
        val payload = IsoTpAssembler.payloadFor(raw, 0x41, 0x0C, "7E8")
        assertContentEquals(byteArrayOf(0x41, 0x0C, 0x1A, 0xF8.toByte()), payload)
    }

    @Test
    fun singleFrameUnspacedAth1() {
        val raw = "7E804410C1AF8>"
        val payload = IsoTpAssembler.payloadFor(raw, 0x41, 0x0C, "7E8")
        assertContentEquals(byteArrayOf(0x41, 0x0C, 0x1A, 0xF8.toByte()), payload)
    }

    @Test
    fun multiFrameAth1Assembles2181() {
        val payload = byteArrayOf(
            0x61, 0x81.toByte(),
            0x2E, 0x14, 0x2E, 0x10, 0x2E, 0x12, 0x2E, 0x16,
            0x2E, 0x18, 0x2E, 0x11, 0x2E, 0x13, 0x2E, 0x15,
        )
        val raw = IsoTpAssembler.encodeAth1("7EA", payload) + "\r>"
        val assembled = IsoTpAssembler.payloadFor(raw, 0x61, 0x81, "7EA")
        assertContentEquals(payload, assembled)
    }

    @Test
    fun cafFormattedMultiFrame() {
        val raw = """
            014
            0: 49 02 01 31 44 34
            1: 47 50 30 30 52 35 35
            2: 42 31 32 33 34 35 36
        """.trimIndent() + "\r>"
        val messages = IsoTpAssembler.assemble(raw)
        assertEquals(1, messages.size)
        assertEquals(0x14, messages[0].payload.size)
        assertEquals(0x49, messages[0].payload[0].toInt() and 0xFF)
    }

    @Test
    fun prefersRequestedCanIdWhenTwoEcusAnswer() {
        val raw = "7E804410C0000\r7EA0441010000\r>"
        val payload = IsoTpAssembler.payloadFor(raw, 0x41, 0x01, "7EA")
        assertTrue(payload != null && payload[1] == 0x01.toByte())
    }

    @Test
    fun missingConsecutiveFrameIsFlaggedShort() {
        val payload = byteArrayOf(
            0x61, 0x81.toByte(),
            0x2E, 0x14, 0x2E, 0x10, 0x2E, 0x12, 0x2E, 0x16,
            0x2E, 0x18, 0x2E, 0x11, 0x2E, 0x13, 0x2E, 0x15,
        )
        val lines = IsoTpAssembler.encodeAth1("7EA", payload).split('\r')
        val raw = lines.filterIndexed { index, _ -> index != 1 }.joinToString("\r") + "\r>"
        val messages = IsoTpAssembler.assemble(raw)
        assertEquals(1, messages.size)
        assertTrue(!messages[0].complete)
        assertTrue(IsoTpAssembler.payloadFor(raw, 0x61, 0x81, "7EA") == null)
    }

    @Test
    fun noDataLineDoesNotBecomeStrayBytes() {
        val messages = IsoTpAssembler.assemble("NO DATA\rSTOPPED\r>")
        assertTrue(messages.isEmpty())
    }

    @Test
    fun cafMissingIndexIsFlaggedShort() {
        val raw = """
            014
            0: 49 02 01 31 44 34
            2: 42 31 32 33 34 35 36
        """.trimIndent() + "\r>"
        val messages = IsoTpAssembler.assemble(raw)
        assertEquals(1, messages.size)
        assertTrue(!messages[0].complete)
    }
}
