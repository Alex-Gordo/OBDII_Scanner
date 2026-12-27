package dev.is300h.obd.pid

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/**
 * SAE J1979 Mode 01 (current data) decoders.
 *
 * These formulas are from the public OBD-II PID list (ISO 15031-5 / SAE J1979).
 * Fuel level (012F) is commonly supported but not guaranteed — the UI shows
 * "no response" when the ECU stays silent.
 *
 * Request:  01 xx
 * Response: 41 xx [A] [B] ...
 */
object Mode01Decoder {

    data class LiveSample(
        val rpm: Double? = null,
        val speedKmh: Int? = null,
        val coolantC: Int? = null,
        val intakeAirC: Int? = null,
        val engineLoadPct: Double? = null,
        val throttlePct: Double? = null,
        val controlModuleVoltage: Double? = null,
        val fuelLevelPct: Double? = null,
        val hybridSocPct: Double? = null,
        val mafGps: Double? = null,
        val fuelRateLph: Double? = null,
        val distanceSinceClearKm: Int? = null,
        /** Raw accelerator pedal sensor. It rests above zero. Only read for the engine sound. */
        val acceleratorPedalPct: Double? = null,
        val noResponse: Set<Int> = emptySet(),
    )

    val DASHBOARD_PIDS: List<Int> = listOf(0x0C, 0x0D, 0x05, 0x0F, 0x04, 0x11, 0x42, 0x2F)

    /** Accelerator pedal position D. Many cars support it, but not all. */
    const val PEDAL_PID = 0x49

    /** Extra Mode 01 PIDs used by trip fuel estimates and the used-car check. */
    val TRIP_PIDS: List<Int> = listOf(0x10, 0x5E, 0x31)

    fun decode(pid: Int, payload: ByteArray): Double? {
        if (payload.size < 2) return null
        if (Hex.u8(payload[0]) != 0x41 || Hex.u8(payload[1]) != pid) return null
        val data = payload.copyOfRange(2, payload.size)
        return when (pid) {
            0x04 -> data.getOrNull(0)?.let { Hex.u8(it) * 100.0 / 255.0 }
            0x05 -> data.getOrNull(0)?.let { Hex.u8(it) - 40.0 }
            0x0C -> if (data.size >= 2) Hex.u16(data[0], data[1]) / 4.0 else null
            0x0D -> data.getOrNull(0)?.let { Hex.u8(it).toDouble() }
            0x0F -> data.getOrNull(0)?.let { Hex.u8(it) - 40.0 }
            0x11 -> data.getOrNull(0)?.let { Hex.u8(it) * 100.0 / 255.0 }
            0x2F -> data.getOrNull(0)?.let { Hex.u8(it) * 100.0 / 255.0 }
            0x42 -> if (data.size >= 2) Hex.u16(data[0], data[1]) / 1000.0 else null
            PEDAL_PID -> data.getOrNull(0)?.let { Hex.u8(it) * 100.0 / 255.0 }
            0x5B -> data.getOrNull(0)?.let { Hex.u8(it) * 100.0 / 255.0 }
            // MAF g/s, fuel rate L/h, distance since codes cleared km — SAE J1979.
            0x10 -> if (data.size >= 2) Hex.u16(data[0], data[1]) / 100.0 else null
            0x5E -> if (data.size >= 2) Hex.u16(data[0], data[1]) * 0.05 else null
            0x31 -> if (data.size >= 2) Hex.u16(data[0], data[1]).toDouble() else null
            0x1F -> if (data.size >= 2) Hex.u16(data[0], data[1]).toDouble() else null
            else -> null
        }
    }

    fun decodeFromRaw(pid: Int, raw: String): Double? {
        val payload = IsoTpAssembler.payloadFor(
            raw = raw,
            positiveSid = 0x41,
            pid = pid,
            preferCanId = "7E8",
            echoCommand = "01${Fmt.hexByte(pid)}",
        ) ?: IsoTpAssembler.assemble(raw).firstOrNull()?.payload
        return payload?.let { decode(pid, it) }
    }

    /** Store one reading. A null [value] clears the field, so an old number is never shown as live. */
    fun apply(sample: LiveSample, pid: Int, value: Double?): LiveSample {
        val next = sample.copy(
            noResponse = if (value == null) sample.noResponse + pid else sample.noResponse - pid,
        )
        return when (pid) {
            0x0C -> next.copy(rpm = value)
            0x0D -> next.copy(speedKmh = value?.toInt())
            0x05 -> next.copy(coolantC = value?.toInt())
            0x0F -> next.copy(intakeAirC = value?.toInt())
            0x04 -> next.copy(engineLoadPct = value)
            0x11 -> next.copy(throttlePct = value)
            0x42 -> next.copy(controlModuleVoltage = value)
            0x2F -> next.copy(fuelLevelPct = value)
            0x5B -> next.copy(hybridSocPct = value)
            0x10 -> next.copy(mafGps = value)
            0x5E -> next.copy(fuelRateLph = value)
            PEDAL_PID -> next.copy(acceleratorPedalPct = value)
            0x31 -> next.copy(distanceSinceClearKm = value?.toInt())
            else -> next
        }
    }
}
