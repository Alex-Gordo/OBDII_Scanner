package dev.is300h.obd.pid

import dev.is300h.obd.elm.IsoTpEncoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GroupedReplyTest {
    private val asked = listOf(0x0C, 0x0D, 0x05, 0x42)

    private fun bytes(vararg values: Int) = values.map { it.toByte() }.toByteArray()
    private fun reply(id: String, vararg values: Int) = IsoTpEncoder.encodeAth1(id, bytes(*values)) + "\r"

    @Test
    fun aLongReplyIsPutTogetherAndSplit() {
        val got = GroupedReply.split(asked, reply("7E8", 0x41, 0x0C, 0x1A, 0xF8, 0x0D, 0x32, 0x05, 0x7B, 0x42, 0x37, 0x14) + "\r>")
        assertEquals(mapOf(0x0C to 1726.0, 0x0D to 50.0, 0x05 to 83.0, 0x42 to 14.1), got.byPid)
        assertTrue(got.whole)
    }

    @Test
    fun theEngineGoesBeforeAnotherUnitThatAnswersToo() {
        val got = GroupedReply.split(asked, reply("7EA", 0x41, 0x0D, 0x33, 0x42, 0x36, 0xB0) + reply("7E8", 0x41, 0x0D, 0x32) + ">")
        assertEquals(mapOf(0x0D to 50.0, 0x42 to 14.0), got.byPid)
    }

    @Test
    fun aLostFrameGivesNoValuesAndSaysSo() {
        val whole = reply("7E8", 0x41, 0x0C, 0x1A, 0xF8, 0x0D, 0x32, 0x05, 0x7B, 0x42, 0x37, 0x14)
        val got = GroupedReply.split(asked, whole.substringBefore('\r') + "\r>")
        assertTrue(got.byPid.isEmpty() && !got.whole)
    }

    @Test
    fun aReplyThatDoesNotFitIsDroppedInsteadOfGuessed() {
        // A reading that nobody asked for, one cut short, and one that comes twice.
        for (odd in listOf(bytes(0x41, 0x0D, 0x32, 0x2F, 0x10), bytes(0x41, 0x0D, 0x32, 0x0C, 0x1A), bytes(0x41, 0x0D, 0x32, 0x0D, 0x33))) {
            val got = GroupedReply.split(asked, IsoTpEncoder.encodeAth1("7E8", odd) + "\r\r>")
            assertTrue(got.byPid.isEmpty() && !got.whole)
        }
    }

    @Test
    fun twoLinesThatRanTogetherGiveNoValues() {
        val whole = reply("7E8", 0x41, 0x0C, 0x1A, 0xF8, 0x0D, 0x32, 0x05, 0x7B, 0x42, 0x37, 0x14)
        val got = GroupedReply.split(asked, whole.replaceFirst("\r", "") + "\r>")
        assertTrue(got.byPid.isEmpty() && !got.whole)
    }

    @Test
    fun aRefusalIsNoValue() {
        assertTrue(GroupedReply.split(asked, "7E8037F0112\r\r>").byPid.isEmpty())
        assertTrue(GroupedReply.split(asked, "NO DATA\r\r>").byPid.isEmpty())
        assertFalse(GroupedReply.split(asked, "7E8037F0178\r\r>").whole, "it asked for more time")
    }
}
