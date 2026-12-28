package dev.is300h.obd.connection

import dev.is300h.obd.elm.Hex

/** The extra engine values of the ES demo car. Made up, except for the shape of the replies. */
internal fun MockCar.engineReply(cmd: String): String {
    if (!onEngineUds) return NO_DATA
    val data = when (cmd) {
        "221074" -> "0C80" // 250 kPa
        "221043" -> "5050" // 2000 r/min
        "222829" -> "14"
        "221046" -> "28"
        "221F6D" -> "1B03E803E8000000002900" // 10000, 10000, and 410 kPa
        "2210A7" -> "00020000"
        "22105C" -> "820B8000"
        "22102A" -> "82817F807E"
        "22106C" -> "30D4"
        else -> return NO_DATA
    }
    return reply22("708", cmd, Hex.parseBytes(data))
}
