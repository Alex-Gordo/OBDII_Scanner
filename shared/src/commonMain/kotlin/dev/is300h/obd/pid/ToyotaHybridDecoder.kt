package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.vehicle.BlockDecodeStyle

/**
 * Toyota / Lexus hybrid battery decoders.
 *
 * COMMUNITY-SOURCED — VERIFY ON THE CAR.
 * These PIDs are not part of SAE J1979. Formulas come from public Torque Pro
 * Toyota hybrid extended-PID lists, Dr. Prius / Hybrid Assistant notes, Pelican
 * OBDb listings, and comma.ai opendbc address maps. None of them have been
 * validated against the owner's cars.
 */
object ToyotaHybridDecoder {

    /** Community formula: (A*256+B) * 79.99 / 65535. Equivalent within 0.1% to raw/819.2. */
    const val BLOCK_VOLTAGE_SCALE = 79.99 / 65535.0

    fun decodeBlockVoltageWord(a: Int, b: Int): Double =
        ((a and 0xFF) * 256 + (b and 0xFF)) * BLOCK_VOLTAGE_SCALE

    /**
     * Decode a 21 81 payload (`61 81` + data).
     *
     * Prius Gen 3 Torque layout, which this profile follows: block voltages are
     * the leading 16-bit words (V01 at bytes A–B). [blockWords] finds where they
     * end. The next word is aux 12 V `(raw * 79.9 / 65535) - 40`, and the word
     * after that is pack voltage `raw / 10`. Later words are not scanned as extra blocks.
     *
     * IS 300h blocks are typically ~14.4 V (module pairs). ES 300h / TNGA NiMH
     * Techstream lists mix ~16 V and ~32 V sense blocks, so the ES profile uses
     * a wider window. Li-ion cell voltages (~3.7 V) are *not* decoded here;
     * those come from Mode 22 DID 182E on 747.
     */
    fun decode2181(payload: ByteArray, style: BlockDecodeStyle): HybridSnapshot {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x81) {
            return HybridSnapshot(
                pidStatus = mapOf("2181" to "unexpected header"),
                notes = listOf("2181: expected 61 81"),
            )
        }
        val data = payload.copyOfRange(2, payload.size)
        val words = List(data.size / 2) { Hex.u16(data[2 * it], data[2 * it + 1]) * BLOCK_VOLTAGE_SCALE }
        val slots = blockWords(words, style)
        val blocks = withoutEmptySlots(slots, style)
        var i = 2 * slots.size
        var aux: Double? = null
        var pack: Double? = null
        if (i + 1 < data.size) {
            val asAux = Hex.u16(data[i], data[i + 1]) * 79.9 / 65535.0 - 40.0
            if (asAux in 8.0..16.5) {
                aux = asAux
                i += 2
            }
        }
        if (i + 1 < data.size) {
            val asPack = Hex.u16(data[i], data[i + 1]) / 10.0
            if (asPack in 100.0..400.0) pack = asPack
        }
        val snapshot = snapshotFromBlocks(blocks, "block", aux, pack, "2181")
        if (blocks.isEmpty() || blocks.size >= style.minCount) return snapshot
        return snapshot.copy(pidStatus = mapOf("2181" to "ok (${blocks.size} of ${style.minCount})"))
    }

    fun payloadFromRaw(
        raw: String,
        positiveSid: Int,
        pidBytes: ByteArray,
        preferCanId: String,
        request: String,
    ): ByteArray? = IsoTpAssembler.payloadFor(raw, positiveSid, pidBytes, preferCanId, request)
}
