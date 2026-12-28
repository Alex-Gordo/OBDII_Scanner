package dev.is300h.obd.selftest

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/** Mode 06 on CAN: which self-tests a car has, and their last results. Several ECUs may answer. */
internal object Mode06Decoder {
    /** Monitor numbers whose replies list the next 32 monitors instead of results. */
    val LISTS = listOf(0x00, 0x20, 0x40, 0x60, 0x80, 0xA0)
    private const val REPLY = 0x46
    private const val BLOCK = 9

    /** The monitors that [raw], the reply to the list request [list], names. */
    fun supported(list: Int, raw: String): Set<Int> = replies(raw)
        .filter { it.size >= 6 && Hex.u8(it[1]) == list }
        .flatMap { bytes -> (0 until 32).filter { bit -> Hex.u8(bytes[2 + bit / 8]) and (0x80 shr bit % 8) != 0 } }
        .map { list + 1 + it }.toSet()

    /** Each result has nine bytes: monitor, test, unit, then the value and its limits as 16-bit words. */
    fun results(monitor: Int, raw: String): List<MonitorResult> = replies(raw).flatMap { bytes ->
        (1..bytes.size - BLOCK step BLOCK).filter { Hex.u8(bytes[it]) == monitor }.map { at ->
            val unit = Hex.u8(bytes[at + 2])
            fun word(offset: Int): Int {
                val value = Hex.u8(bytes[at + offset]) shl 8 or Hex.u8(bytes[at + offset + 1])
                return if (MonitorUnits.isSigned(unit)) value.toShort().toInt() else value
            }
            MonitorResult(monitor, Hex.u8(bytes[at + 1]), unit, word(3), word(5), word(7))
        }
    }

    private fun replies(raw: String): List<ByteArray> = IsoTpAssembler.assemble(raw)
        .filter { it.complete && it.payload.isNotEmpty() && Hex.u8(it.payload[0]) == REPLY }.map { it.payload }
}
