package dev.is300h.obd.sensors

import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler
import dev.is300h.obd.elm.Fmt

enum class SensorGroup(val title: String) {
    CAR("The car's own checks"),
    ENGINE("Engine"),
    ENGINE_EXTRA("Engine, extra Lexus readings"),
    AIR_FUEL("Air, fuel and exhaust"),
    BATTERY("Hybrid battery"),
    MOTORS("Motors and inverter"),
    OTHER("12 V and other"),
}

/** One SAE J1979 Mode 01 reading. [value] gets the data bytes, of which there are at least [size]. */
class StandardSensor(
    val pid: Int,
    val name: String,
    val group: SensorGroup,
    val unit: String,
    val decimals: Int,
    val size: Int,
    private val value: (IntArray) -> Double,
) {
    /** Null when [raw] holds no complete answer to this reading. */
    fun decode(raw: String): Double? = dataBytes(pid, raw)?.takeIf { it.size >= size }?.let(value)

    fun text(value: Double): String = "${Fmt.fixed(value, decimals)} $unit".trim()

    companion object {
        /** The bytes after `41` and the PID. The engine's answer goes before that of other ECUs. */
        fun dataBytes(pid: Int, raw: String): IntArray? =
            IsoTpAssembler.payloadFor(raw, positiveSid = 0x41, pid = pid, preferCanId = "7E8")
                ?.drop(2)?.map(Hex::u8)?.toIntArray()
    }
}
