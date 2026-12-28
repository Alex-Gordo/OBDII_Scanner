package dev.is300h.obd.pid

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/**
 * Mode 01 PID 01 — MIL status, stored DTC count, and readiness monitors.
 * SAE J1979. Spark vs compression ignition is inferred from byte B bit 3.
 */
object ReadinessDecoder {
    data class Monitor(val name: String, val supported: Boolean, val complete: Boolean)

    data class Status(
        val milOn: Boolean,
        val dtcCount: Int,
        val compressionIgnition: Boolean,
        val monitors: List<Monitor>,
    )

    fun decode(payload: ByteArray): Status? {
        if (payload.size < 6) return null
        if (Hex.u8(payload[0]) != 0x41 || Hex.u8(payload[1]) != 0x01) return null
        val a = Hex.u8(payload[2])
        val b = Hex.u8(payload[3])
        val c = Hex.u8(payload[4])
        val d = Hex.u8(payload[5])
        val mil = a and 0x80 != 0
        val count = a and 0x7F
        val diesel = b and 0x08 != 0
        val monitors = mutableListOf<Monitor>()
        monitors += Monitor("Misfire", b and 0x01 != 0, b and 0x10 == 0)
        monitors += Monitor("Fuel system", b and 0x02 != 0, b and 0x20 == 0)
        monitors += Monitor("Components", b and 0x04 != 0, b and 0x40 == 0)
        if (diesel) {
            monitors += Monitor("NMHC catalyst", c and 0x01 != 0, d and 0x01 == 0)
            monitors += Monitor("NOx aftertreatment", c and 0x02 != 0, d and 0x02 == 0)
            monitors += Monitor("Boost pressure", c and 0x08 != 0, d and 0x08 == 0)
            monitors += Monitor("Exhaust gas sensor", c and 0x20 != 0, d and 0x20 == 0)
            monitors += Monitor("PM filter", c and 0x40 != 0, d and 0x40 == 0)
            monitors += Monitor("EGR/VVT", c and 0x80 != 0, d and 0x80 == 0)
        } else {
            monitors += Monitor("Catalyst", c and 0x01 != 0, d and 0x01 == 0)
            monitors += Monitor("Heated catalyst", c and 0x02 != 0, d and 0x02 == 0)
            monitors += Monitor("Evaporative system", c and 0x04 != 0, d and 0x04 == 0)
            monitors += Monitor("Secondary air", c and 0x08 != 0, d and 0x08 == 0)
            monitors += Monitor("A/C refrigerant", c and 0x10 != 0, d and 0x10 == 0)
            monitors += Monitor("Oxygen sensor", c and 0x20 != 0, d and 0x20 == 0)
            monitors += Monitor("Oxygen sensor heater", c and 0x40 != 0, d and 0x40 == 0)
            monitors += Monitor("EGR/VVT", c and 0x80 != 0, d and 0x80 == 0)
        }
        return Status(mil, count, diesel, monitors)
    }

    /** Any ECU can switch the light on, for example the hybrid one. Null when none answered. */
    fun lightOn(raw: String): Boolean? =
        IsoTpAssembler.assemble(raw).filter { it.complete }.mapNotNull { decode(it.payload)?.milOn }
            .takeIf { it.isNotEmpty() }?.any { it }

    fun decodeFromRaw(raw: String): Status? {
        val payload = IsoTpAssembler.payloadFor(raw, 0x41, 0x01, "7E8", "0101")
            ?: IsoTpAssembler.assemble(raw).firstOrNull()?.payload
        return payload?.let { decode(it) }
    }
}
