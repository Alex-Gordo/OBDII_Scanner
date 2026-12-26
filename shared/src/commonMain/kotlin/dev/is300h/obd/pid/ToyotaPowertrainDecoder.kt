package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex

/**
 * Toyota hybrid powertrain decoders used by the overview screen.
 *
 * COMMUNITY-SOURCED — VERIFY ON THE CAR.
 * Byte layouts follow public Torque Gen 3 PID lists (7E2 Mode 21) and Pelican /
 * Camry Hybrid Mode 22 listings on 7D2. See PIDS.md.
 */
object ToyotaPowertrainDecoder {

    data class MgChannel(
        val tempC: Double?,
        val rpm: Double?,
    )

    /** 21 61 / 21 62: A = temp−40, D/E = RPM−32768. */
    fun decodeMode21Mg(payload: ByteArray, pid: Int): MgChannel? {
        if (payload.size < 7 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != pid) return null
        val data = payload.copyOfRange(2, payload.size)
        val temp = data.getOrNull(0)?.let { Hex.u8(it) - 40.0 }?.takeIf { it in -40.0..215.0 }
        val rpm = if (data.size >= 5) (Hex.u16(data[3], data[4]) - 32768).toDouble() else null
        return MgChannel(temp, rpm)
    }

    /** 21 67 / 21 68: (A*256+B)/8 − 4096 Nm. */
    fun decodeMode21Torque(payload: ByteArray, pid: Int): Double? {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != pid) return null
        val data = payload.copyOfRange(2, payload.size)
        if (data.size < 2) return null
        val nm = Hex.u16(data[0], data[1]) / 8.0 - 4096.0
        return nm.takeIf { it in -4096.0..4096.0 }
    }

    /** 21 70 / 21 71: A − 40 °C. */
    fun decodeMode21TempA(payload: ByteArray, pid: Int): Double? {
        if (payload.size < 3 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != pid) return null
        return (Hex.u8(payload[2]) - 40.0).takeIf { it in -40.0..215.0 }
    }

    /** 21 75: inverter coolant is byte D − 40. */
    fun decode2175Coolant(payload: ByteArray): Double? {
        if (payload.size < 6 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x75) return null
        return (Hex.u8(payload[5]) - 40.0).takeIf { it in -40.0..215.0 }
    }

    /** 21 95: each data byte / 1000 Ω. */
    fun decode2195Resistances(payload: ByteArray): List<Double> {
        if (payload.size < 3 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x95) return emptyList()
        return payload.copyOfRange(2, payload.size).map { Hex.u8(it) / 1000.0 }.filter { it in 0.001..0.255 }
    }

    /** 21 9B: cooling fan mode is byte B, 0–6. Read-only; this app never forces the fan. */
    fun decode219BFanMode(payload: ByteArray): Int? {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x9B) return null
        return Hex.u8(payload[3]).takeIf { it in 0..6 }
    }

    /**
     * 22 10 A0 / 10 A1 on 7D2.
     * Pelican Camry/ES: RPM bits 0–15 of the data (`raw−32768`);
     * torque bits 48–63 (`raw/8−4096`).
     */
    fun decodeMode22Mg(payload: ByteArray, didHi: Int, didLo: Int): Pair<Double?, Double?> {
        if (payload.size < 5 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != didHi || Hex.u8(payload[2]) != didLo
        ) {
            return null to null
        }
        val data = payload.copyOfRange(3, payload.size)
        val rpm = if (data.size >= 2) (Hex.u16(data[0], data[1]) - 32768).toDouble() else null
        val torque = if (data.size >= 8) Hex.u16(data[6], data[7]) / 8.0 - 4096.0 else null
        return rpm to torque?.takeIf { it in -4096.0..4096.0 }
    }

    /** 22 10 A4 / 10 A5 / 10 B2: first data byte − 40 °C. */
    fun decodeMode22Temp(payload: ByteArray, didHi: Int, didLo: Int): Double? {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != didHi || Hex.u8(payload[2]) != didLo
        ) {
            return null
        }
        return (Hex.u8(payload[3]) - 40.0).takeIf { it in -40.0..215.0 }
    }

    /** 22 7A76: A * 20 / 51. ScanGauge / Gen IV community, Low confidence on ES. */
    fun decode227A76Soc(payload: ByteArray): Double? {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x7A || Hex.u8(payload[2]) != 0x76
        ) {
            return null
        }
        return (Hex.u8(payload[3]) * 20.0 / 51.0).takeIf { it in 0.0..100.0 }
    }

    /**
     * 22 7A53: ScanGauge lists pack voltage as C*4. Current layout varies by
     * year; we only take voltage from byte C when the reply is long enough.
     */
    fun decode227A53Voltage(payload: ByteArray): Double? {
        if (payload.size < 6 || Hex.u8(payload[0]) != 0x62 ||
            Hex.u8(payload[1]) != 0x7A || Hex.u8(payload[2]) != 0x53
        ) {
            return null
        }
        val volts = Hex.u8(payload[5]) * 4.0
        return volts.takeIf { it in 100.0..400.0 }
    }

    /**
     * SAE J1979 01 9A. Six data bytes: A support, B mode, C/D voltage raw/64,
     * E/F signed current / 10. Pelican lists this on 7E2 for some Lexus years.
     */
    fun decode019A(payload: ByteArray): Pair<Double?, Double?> {
        if (payload.size < 8 || Hex.u8(payload[0]) != 0x41 || Hex.u8(payload[1]) != 0x9A) {
            return null to null
        }
        val voltage = Hex.u16(payload[4], payload[5]) / 64.0
        val current = Hex.s16(payload[6], payload[7]) / 10.0
        return voltage.takeIf { it in 50.0..500.0 } to current.takeIf { it in -400.0..400.0 }
    }
}
