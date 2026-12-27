package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex

/** Mode 21 / 01 pack temperatures, charge, current, and resistance on 7E2. COMMUNITY-SOURCED — VERIFY ON THE CAR. See [ToyotaHybridDecoder] and PIDS.md. */
object ToyotaPackDecoder {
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
     * Current: (A*256+B)/100 - 327.68 amps. SOC max/min: G/2 and H/2.
     * Charge / discharge limits: C/2−64 kW and D/2−64 kW (Torque Gen 3 list).
     */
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

    /** 21 95: each data byte / 1000 Ω. */
    fun decode2195Resistances(payload: ByteArray): List<Double> {
        if (payload.size < 3 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x95) return emptyList()
        return payload.copyOfRange(2, payload.size).map { Hex.u8(it) / 1000.0 }.filter { it in 0.001..0.255 }
    }
}
