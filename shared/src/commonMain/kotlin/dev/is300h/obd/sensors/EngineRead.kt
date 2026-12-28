package dev.is300h.obd.sensors

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.elm.IsoTpAssembler

/** One value inside the reply to an [EngineRead]. [bytes] is where it starts and ends, counted after the request's echo. */
class EngineValue(
    val name: String,
    val unit: String,
    val decimals: Int,
    val bytes: IntRange,
    private val scale: (Int) -> Double,
) {
    fun decode(data: List<Int>): Double = scale(data.slice(bytes).fold(0) { sum, byte -> sum * 256 + byte })

    fun text(value: Double): String = "${Fmt.fixed(value, decimals)} $unit".trim()
}

/** One UDS service 22 request to the engine unit, for example "221074". Service 22 only reads. */
class EngineRead(val request: String, val values: List<EngineValue>) {
    /** The decoded values in the order of [values]. Null when [raw] holds no complete answer to this request. */
    fun decode(raw: String): List<Double>? {
        val id = Hex.parseBytes(request.drop(2))
        val data = IsoTpAssembler.assemble(raw, request)
            .firstOrNull { it.canId == REPLY_ID && it.complete && it.payload.size > id.size && Hex.u8(it.payload[0]) == 0x62 }
            ?.payload?.takeIf { it.copyOfRange(1, 1 + id.size).contentEquals(id) }
            ?.drop(1 + id.size)?.map(Hex::u8) ?: return null
        return values.takeIf { all -> all.all { it.bytes.last < data.size } }?.map { it.decode(data) }
    }

    companion object {
        const val REQUEST_ID = "700"
        const val REPLY_ID = "708"
        const val NOTE = "These answered on another 2019 ES 300h and are not yet confirmed on your car. " +
            "No limits are known, so nothing is judged. Adapted from OBDb, CC BY-SA 4.0."
    }
}
