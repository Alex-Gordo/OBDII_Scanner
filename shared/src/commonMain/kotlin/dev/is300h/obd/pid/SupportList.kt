package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/** Modes 01 and 06 list what a car has in the same way: 32 bits for the 32 numbers after the one asked for. */
internal object SupportList {
    /** The lists for all numbers up to FF. */
    val ALL = (0x00..0xE0 step 0x20).toList()

    /** The numbers that [raw], the reply to list request [list], names. Several ECUs may answer. */
    fun named(replySid: Int, list: Int, raw: String): Set<Int> = IsoTpAssembler.assemble(raw)
        .filter { it.complete }.map { it.payload }
        .filter { it.size >= 6 && Hex.u8(it[0]) == replySid && Hex.u8(it[1]) == list }
        .flatMap { bytes -> (0 until 32).filter { bit -> Hex.u8(bytes[2 + bit / 8]) and (0x80 shr bit % 8) != 0 } }
        .map { list + 1 + it }.toSet()

    /** A list number itself, which holds no reading. */
    fun isList(number: Int): Boolean = number % 0x20 == 0
}
