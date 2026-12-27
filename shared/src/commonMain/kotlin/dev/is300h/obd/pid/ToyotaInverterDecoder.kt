package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex

/** Inverter, coolant, and cooling-fan decoders. COMMUNITY-SOURCED — VERIFY ON THE CAR. See [ToyotaPowertrainDecoder] and PIDS.md. */
object ToyotaInverterDecoder {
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

    /** 21 9B: cooling fan mode is byte B, 0–6. Read-only; this app never forces the fan. */
    fun decode219BFanMode(payload: ByteArray): Int? {
        if (payload.size < 4 || Hex.u8(payload[0]) != 0x61 || Hex.u8(payload[1]) != 0x9B) return null
        return Hex.u8(payload[3]).takeIf { it in 0..6 }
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
}
