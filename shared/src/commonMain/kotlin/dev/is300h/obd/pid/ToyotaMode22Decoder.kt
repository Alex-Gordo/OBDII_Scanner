package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex

/**
 * Mode 22 battery decoders on 7D2 and 747.
 * COMMUNITY-SOURCED — VERIFY ON THE CAR. See [ToyotaHybridDecoder] and PIDS.md.
 */
object ToyotaMode22Decoder {
    /** Mode 22 DID 1F5B on 7D2: A * 100 / 255. Community / Pelican, unverified here. */
    fun decode221F5B(payload: ByteArray): Double? {
        if (!isReply(payload, 0x1F, 0x5B, minSize = 4)) return null
        return (Hex.u8(payload[3]) * 100.0 / 255.0).takeIf { it in 0.0..100.0 }
    }

    /**
     * Mode 22 DID 1819 on 747: block / stack average voltages.
     * Community Corolla/Prius lists use INT16/12800. Pelican cell DIDs use *5/65535.
     * We try /12800 first and keep values that look like cell or block averages.
     */
    fun decode221819(payload: ByteArray): HybridSnapshot {
        if (!isReply(payload, 0x18, 0x19, minSize = 5)) {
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
        if (!isReply(payload, 0x18, 0x2E, minSize = 5)) {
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
        if (!isReply(payload, 0x18, 0x14, minSize = 5)) {
            return emptyList()
        }
        val names = (1..16).map { "T$it" }
        return decodeTempWords(payload.copyOfRange(3, payload.size), names)
    }

    /** Mode 22 DID 181D on 747: (INT16 - 32768) / 100 amps. Community Corolla list. */
    fun decode22181D(payload: ByteArray): Double? {
        if (!isReply(payload, 0x18, 0x1D, minSize = 5)) {
            return null
        }
        return Hex.u16(payload[3], payload[4]) / 100.0 - 327.68
    }

    /** 22 7A76: A * 20 / 51. ScanGauge / Gen IV community, Low confidence on ES. */
    fun decode227A76Soc(payload: ByteArray): Double? {
        if (!isReply(payload, 0x7A, 0x76, minSize = 4)) {
            return null
        }
        return (Hex.u8(payload[3]) * 20.0 / 51.0).takeIf { it in 0.0..100.0 }
    }

    /**
     * 22 7A53: ScanGauge lists pack voltage as C*4. Current layout varies by
     * year; we only take voltage from byte C when the reply is long enough.
     */
    fun decode227A53Voltage(payload: ByteArray): Double? {
        if (!isReply(payload, 0x7A, 0x53, minSize = 6)) {
            return null
        }
        val volts = Hex.u8(payload[5]) * 4.0
        return volts.takeIf { it in 100.0..400.0 }
    }

    private fun isReply(payload: ByteArray, didHi: Int, didLo: Int, minSize: Int): Boolean =
        payload.size >= minSize && Hex.u8(payload[0]) == 0x62 &&
            Hex.u8(payload[1]) == didHi && Hex.u8(payload[2]) == didLo
}
