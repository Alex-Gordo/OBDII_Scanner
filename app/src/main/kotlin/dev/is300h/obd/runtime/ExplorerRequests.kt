package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.explorer.ExplorerTarget
import dev.is300h.obd.explorer.mode21Range

/** One request, or a range of Mode 21 requests up to [scanTo]. Null when the range is not hex. */
internal fun explorerRequests(request: String, scanTo: String?): List<String>? {
    val compact = request.replace(" ", "").uppercase()
    if (scanTo.isNullOrBlank() || compact.length < 4 || !compact.startsWith("21")) return listOf(compact)
    val from = compact.substring(2, 4).toIntOrNull(16) ?: return null
    val to = scanTo.trim().removePrefix("0x").removePrefix("0X").toIntOrNull(16) ?: return null
    return mode21Range(from, to)
}

/** One request at a time, so dashboard, hybrid, and alert polls can run between explorer reads. */
internal suspend fun readOnce(session: Elm327Session, target: ExplorerTarget, request: String): String = session.withBus {
    when (target) {
        is ExplorerTarget.Ecu -> session.selectEcu(target.requestHeader, target.responseHeader)
        else -> session.restoreFunctional()
    }
    val reply = session.send(request, timeoutMs = 4_000)
    session.restoreFunctional()
    reply
}
