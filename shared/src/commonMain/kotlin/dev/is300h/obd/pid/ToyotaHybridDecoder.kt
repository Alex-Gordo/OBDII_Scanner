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
     * the leading 16-bit words (V01 at bytes A–B). The first word outside
     * [style.minV, style.maxV] ends the block list. The next word is aux 12 V
     * `(raw * 79.9 / 65535) - 40`, and the word after that is pack voltage
     * `raw / 10`. Later words are not scanned as extra blocks.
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
        val blocks = mutableListOf<Double>()
        var i = 0
        while (i + 1 < data.size) {
            val asBlock = Hex.u16(data[i], data[i + 1]) * BLOCK_VOLTAGE_SCALE
            if (asBlock !in style.minV..style.maxV) break
            blocks += asBlock
            i += 2
        }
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
        return snapshotFromBlocks(blocks, "block", aux, pack, "2181")
    }

    /**
     * 21 87 — intake + pack temperature probes.
     * Community Celsius formula: raw * 255.9 / 65535 - 50.
     */
    fun decode2187(payload: ByteArray): List<NamedTemp> {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x87) {
            return emptyList()
        }
        return decodeTempWords(payload.copyOfRange(2, payload.size), listOf("HV intake", "TB1", "TB2", "TB3", "TB4", "TB5"))
    }

    /**
     * 21 01 — Torque lists SOC as byte V (0-based data index 21) with V * 20 / 51.
     * Pelican lists the same byte for ES 300h as bits 168–175 of the 21 01 reply.
     */
    fun decode2101Soc(payload: ByteArray): Double? {
        if (payload.size < 3 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x01) return null
        val data = payload.copyOfRange(2, payload.size)
        if (data.size <= 21) return null
        val raw = Hex.u8(data[21])
        // 0x00 and 0xFF are treated as empty / saturated, not a real 0% or 100% pack.
        if (raw == 0x00 || raw == 0xFF) return null
        val pct = raw * 20.0 / 51.0
        return pct.takeIf { it in 0.0..100.0 }
    }

    /** 01 5B on header 7E2. SAE remaining-life byte; Toyota community treats it as SOC. */
    fun decode015BSoc(payload: ByteArray): Double? {
        if (payload.size < 3 || Hex.u8(payload[0]) != 0x41 || Hex.u8(payload[1]) != 0x5B) return null
        val pct = Hex.u8(payload[2]) * 100.0 / 255.0
        return pct.takeIf { it in 0.0..100.0 }
    }

    data class Pack2198(
        val currentA: Double?,
        val socMinPercent: Double?,
        val socMaxPercent: Double?,
        val chargeLimitKw: Double?,
        val dischargeLimitKw: Double?,
    )

    /**
     * 21 98 — pack current and SOC min/max on many Toyota hybrids.
     * Current: (A*256+B)/100 - 327.68 amps. SOC min/max: G/2 and H/2.
     * Charge / discharge limits: C/2−64 kW and D/2−64 kW (Torque Gen 3 list).
     */
    fun decode2198(payload: ByteArray): Triple<Double?, Double?, Double?> {
        val full = decode2198Full(payload)
        return Triple(full.currentA, full.socMinPercent, full.socMaxPercent)
    }

    fun decode2198Full(payload: ByteArray): Pack2198 {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x98) {
            return Pack2198(null, null, null, null, null)
        }
        val data = payload.copyOfRange(2, payload.size)
        val current = if (data.size >= 2) Hex.u16(data[0], data[1]) / 100.0 - 327.68 else null
        val charge = data.getOrNull(2)?.let { Hex.u8(it) / 2.0 - 64.0 }
        val discharge = data.getOrNull(3)?.let { Hex.u8(it) / 2.0 - 64.0 }
        val socMax = data.getOrNull(6)?.let { Hex.u8(it) / 2.0 }?.takeIf { it in 0.0..100.0 }
        val socMin = data.getOrNull(7)?.let { Hex.u8(it) / 2.0 }?.takeIf { it in 0.0..100.0 }
        return Pack2198(current, socMin, socMax, charge, discharge)
    }

    /** Mode 22 DID 1F5B on 7D2: A * 100 / 255. Community / Pelican, unverified here. */
    fun decode221F5B(payload: ByteArray): Double? {
        if (payload.size < 4) return null
        if (Hex.u8(payload[0]) != 0x62 || Hex.u8(payload[1]) != 0x1F || Hex.u8(payload[2]) != 0x5B) return null
        return (Hex.u8(payload[3]) * 100.0 / 255.0).takeIf { it in 0.0..100.0 }
    }

    /**
     * Mode 22 DID 1819 on 747: block / stack average voltages.
     * Community Corolla/Prius lists use INT16/12800. Pelican cell DIDs use *5/65535.
     * We try /12800 first and keep values that look like cell or block averages.
     */
    fun decode221819(payload: ByteArray): HybridSnapshot {
        if (payload.size < 5 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x18 || Hex.u8(payload[2]) != 0x19
        ) {
            return HybridSnapshot(pidStatus = mapOf("221819" to "unexpected header"))
        }
        val data = payload.copyOfRange(3, payload.size)
        val blocks = mutableListOf<Double>()
        var i = 0
        while (i + 1 < data.size) {
            val raw = Hex.u16(data[i], data[i + 1])
            val v = raw / 12800.0
            if (v in 2.5..5.0 || v in 5.0..40.0) blocks += v
            i += 2
        }
        return snapshotFromBlocks(blocks, "block avg", null, null, "221819")
    }

    /**
     * Mode 22 DID 182E on 747: individual cell voltages, INT16 * 5 / 65535
     * (Pelican ES 300h listing). Used when the pack is Li-ion.
     */
    fun decode22182E(payload: ByteArray): HybridSnapshot {
        if (payload.size < 5 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x18 || Hex.u8(payload[2]) != 0x2E
        ) {
            return HybridSnapshot(pidStatus = mapOf("22182E" to "unexpected header"))
        }
        val data = payload.copyOfRange(3, payload.size)
        val cells = mutableListOf<Double>()
        var i = 0
        while (i + 1 < data.size) {
            val v = Hex.u16(data[i], data[i + 1]) * 5.0 / 65535.0
            if (v in 2.0..5.0) cells += v
            i += 2
        }
        return snapshotFromBlocks(cells, "cell", null, null, "22182E")
    }

    /** Mode 22 DID 1814 on 747: temperature probes, raw * 255.9/65535 - 50. */
    fun decode221814(payload: ByteArray): List<NamedTemp> {
        if (payload.size < 5 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x18 || Hex.u8(payload[2]) != 0x14
        ) {
            return emptyList()
        }
        val names = (1..16).map { "T$it" }
        return decodeTempWords(payload.copyOfRange(3, payload.size), names)
    }

    /** Mode 22 DID 181D on 747: (INT16 - 32768) / 100 amps. Community Corolla list. */
    fun decode22181D(payload: ByteArray): Double? {
        if (payload.size < 5 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x18 || Hex.u8(payload[2]) != 0x1D
        ) {
            return null
        }
        return Hex.u16(payload[3], payload[4]) / 100.0 - 327.68
    }

    fun payloadFromRaw(
        raw: String,
        positiveSid: Int,
        pidBytes: ByteArray,
        preferCanId: String,
        request: String,
    ): ByteArray? = IsoTpAssembler.payloadFor(raw, positiveSid, pidBytes, preferCanId, request)

    private fun decodeTempWords(data: ByteArray, names: List<String>): List<NamedTemp> {
        val out = mutableListOf<NamedTemp>()
        var i = 0
        var n = 0
        while (i + 1 < data.size) {
            val raw = Hex.u16(data[i], data[i + 1])
            val c = raw * 255.9 / 65535.0 - 50.0
            if (c in -40.0..90.0) out += NamedTemp(names.getOrElse(n) { "T${n + 1}" }, c)
            i += 2
            n++
        }
        return out
    }

    private fun snapshotFromBlocks(
        blocks: List<Double>,
        label: String,
        aux: Double?,
        pack: Double?,
        pid: String,
    ): HybridSnapshot {
        val min = blocks.minOrNull()
        val max = blocks.maxOrNull()
        val diff = VoltageDiff.evaluate(blocks)
        return HybridSnapshot(
            blockVolts = blocks,
            blockLabel = label,
            minBlockV = min,
            maxBlockV = max,
            deltaBlockV = diff.pairDeltaV,
            rawDeltaBlockV = diff.rawDeltaV,
            mixedBlockWidths = diff.mixedWidths,
            auxBatteryV = aux,
            packVoltageV = pack,
            pidStatus = mapOf(pid to if (blocks.isEmpty()) "no blocks parsed" else "ok (${blocks.size})"),
            notes = listOf("Parsed ${blocks.size} $label voltage(s) from $pid"),
        )
    }
}
