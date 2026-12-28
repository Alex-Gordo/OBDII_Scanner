package dev.is300h.obd.cartest

import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.SupportList

/** The car's own lists of its standard readings. */
internal class ReadingLists {
    private val supported = mutableSetOf<Int>()
    private var attempts = 0

    var done = false
        private set

    /**
     * Asks for all lists with [ask], which returns null for a stuck adapter. Each list also says whether the next
     * one exists. Returns the readings once the lists are complete, or null when they have to be asked for again.
     */
    suspend fun ask(ask: suspend (Int) -> String?): Set<Int>? {
        attempts++
        var complete = true
        for (list in SupportList.ALL) {
            if (list != 0 && list !in supported) continue
            val named = ask(list)?.let { SupportList.named(REPLY, list, it) }
            if (named.isNullOrEmpty()) complete = false else supported += named
            if (named == null) break
        }
        done = complete || attempts >= MAX_ATTEMPTS
        if (!done) return null
        return supported.ifEmpty { (Mode01Decoder.DASHBOARD_PIDS + Mode01Decoder.TRIP_PIDS).toSet() }
    }

    private companion object {
        const val MAX_ATTEMPTS = 3
        const val REPLY = 0x41
    }
}
