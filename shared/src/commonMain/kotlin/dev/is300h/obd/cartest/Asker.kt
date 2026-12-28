package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText

/** Sends the questions of a [CarTest] and hands on every reply as it came. */
internal class Asker(private val onReply: (CarProbe, String) -> Unit) {
    /** Replies with data so far. */
    var recorded = 0
        private set

    suspend fun select(session: Elm327Session, unit: CarUnit) {
        if (unit != CarUnit.STANDARD) session.selectEcu(unit.requestId, unit.replyId)
    }

    /** Null when the adapter did not finish its answer. */
    suspend fun ask(session: Elm327Session, probe: CarProbe): String? {
        val raw = session.send(probe.request)
        onReply(probe, raw)
        if ('>' !in raw) return null
        if (!ElmText.isNoData(raw)) recorded++
        return raw
    }
}
