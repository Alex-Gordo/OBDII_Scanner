package dev.is300h.obd.faults

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.Mode01Decoder

/**
 * What one ECU measured at the moment it stored [code] (SAE J1979 Mode 02, frame 0).
 * [values] has the same readings as the dashboard. The ones the car did not save are null.
 */
data class FreezeFrame(
    val code: String,
    val ecu: String?,
    val values: Mode01Decoder.LiveSample = Mode01Decoder.LiveSample(),
) {
    /** Label and value of everything the ECU saved, the most telling first. */
    fun readings(): List<Pair<String, String>> = listOfNotNull(
        values.speedKmh?.let { "Speed" to "$it km/h" },
        values.rpm?.let { "Engine speed" to "${Fmt.fixed(it, 0)} r/min" },
        values.engineLoadPct?.let { "Engine load" to "${Fmt.fixed(it, 0)} %" },
        values.throttlePct?.let { "Throttle" to "${Fmt.fixed(it, 0)} %" },
        values.coolantC?.let { "Coolant" to "$it °C" },
        values.intakeAirC?.let { "Intake air" to "$it °C" },
        values.controlModuleVoltage?.let { "12 V system" to "${Fmt.fixed(it, 1)} V" },
        values.hybridSocPct?.let { "Hybrid battery charge" to "${Fmt.fixed(it, 0)} %" },
        values.fuelLevelPct?.let { "Fuel" to "${Fmt.fixed(it, 0)} %" },
    )
}

/**
 * Request:  02 [PID] 00
 * Response: 42 [PID] 00 [the same data bytes as Mode 01]
 *
 * PID 02 names the code that caused the frame. 0000 means that the ECU has no frame.
 */
object FreezeFrameDecoder {
    val PIDS: List<Int> = listOf(0x0D, 0x0C, 0x04, 0x11, 0x05, 0x0F, 0x42, 0x5B, 0x2F)

    fun request(pid: Int): String = "02${Fmt.hexByte(pid)}00"

    /** One empty frame per ECU that has one. */
    fun causes(raw: String): List<FreezeFrame> = replies(raw, 0x02).mapNotNull { (ecu, data) ->
        if (data.size < 2) return@mapNotNull null
        DtcDecoder.decodePair(Hex.u8(data[0]), Hex.u8(data[1]))?.let { FreezeFrame(it, ecu) }
    }

    /** [frames] with the reading of [pid] filled in, each from its own ECU only. */
    fun add(frames: List<FreezeFrame>, pid: Int, raw: String): List<FreezeFrame> {
        val byEcu = replies(raw, pid).toMap()
        return frames.map { frame ->
            val data = byEcu[frame.ecu] ?: return@map frame
            // Mode 01 has the same formulas, without the frame number.
            val value = Mode01Decoder.decode(pid, byteArrayOf(0x41, pid.toByte()) + data)
            frame.copy(values = Mode01Decoder.apply(frame.values, pid, value))
        }
    }

    private fun replies(raw: String, pid: Int): List<Pair<String?, ByteArray>> =
        IsoTpAssembler.assemble(raw).filter { message ->
            val p = message.payload
            message.complete && p.size > 3 && Hex.u8(p[0]) == 0x42 && Hex.u8(p[1]) == pid && Hex.u8(p[2]) == 0
        }.map { it.canId to it.payload.copyOfRange(3, it.payload.size) }
}
