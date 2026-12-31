package dev.is300h.obd.pid

import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/**
 * The reply to one Mode 01 request for several readings: 41, then each reading's number and its bytes.
 * The numbers have no separator, so a reading can only be found when the size of every reading before it is known.
 */
internal object GroupedReply {
    /** The most readings that SAE J1979 allows in one request. */
    const val MOST = 6

    /** Three characters of address and eight bytes. */
    private const val LONGEST_LINE = 19

    /** Data bytes of each reading that may be asked for in a group. */
    private val SIZES = mapOf(
        0x04 to 1, 0x05 to 1, 0x0C to 2, 0x0D to 1, 0x0F to 1, 0x10 to 2, 0x11 to 1,
        0x2F to 1, 0x31 to 2, 0x42 to 2, 0x49 to 1, 0x5E to 2,
    )

    class Values(val byPid: Map<Int, Double>, /** False when part of a reply was lost, so a missing reading means nothing. */ val whole: Boolean)

    /** Every value in [raw]. A reply that does not fit [asked] byte for byte is dropped, because its values could be wrong. */
    fun split(asked: List<Int>, raw: String): Values {
        // Characters lost on the way can join two lines, and then a value may be made of both.
        if (ElmText.clean(raw).lines.any { line -> line.count { it != ' ' } > LONGEST_LINE }) return Values(emptyMap(), whole = false)
        val messages = IsoTpAssembler.assemble(raw).filter { it.payload.isNotEmpty() && Hex.u8(it.payload[0]) == 0x41 || !it.complete }
        val found = mutableMapOf<Int, Double>()
        var whole = !IsoTpAssembler.leftPending(raw)
        // The engine's answer goes before that of other control units.
        for (message in messages.sortedBy { if (it.canId.equals("7E8", ignoreCase = true)) 0 else 1 }) {
            val part = if (message.complete) splitOne(asked, message.payload) else null
            if (part == null) whole = false
            part?.forEach { (pid, value) -> if (pid !in found) found[pid] = value }
        }
        return Values(found, whole)
    }

    private fun splitOne(asked: List<Int>, payload: ByteArray): Map<Int, Double>? {
        val values = mutableMapOf<Int, Double>()
        var at = 1
        while (at < payload.size) {
            val pid = Hex.u8(payload[at])
            val end = at + 1 + (SIZES[pid] ?: return null)
            if (pid !in asked || pid in values || end > payload.size) return null
            values[pid] = Mode01Decoder.decode(pid, byteArrayOf(0x41) + payload.copyOfRange(at, end)) ?: return null
            at = end
        }
        return values
    }
}
