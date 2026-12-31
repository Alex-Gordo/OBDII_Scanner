package dev.is300h.obd.session

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.vehicle.HybridQuery

/**
 * Remembers which hybrid queries this car never answers. The lists come from other owners, so some do not fit,
 * and each silent one costs the adapter's whole waiting time. One instance belongs to one connection.
 *
 * A control unit can wake up late, so each query is tried again a minute after its last try. That goes by time, because
 * the slow queries are not part of every poll. An alert may depend on them.
 */
class SilentQueries(private val now: () -> Long) {
    private val misses = mutableMapOf<String, Int>()
    private val answered = mutableSetOf<String>()
    private val triedMs = mutableMapOf<String, Long>()

    /** What to ask in this poll. */
    fun worthAsking(queries: List<HybridQuery>): List<HybridQuery> = queries.filter {
        (misses[it.id] ?: 0) < MAX_MISSES || now() - (triedMs[it.id] ?: 0L) >= RETRY_MS
    }

    /** A poll in which nothing answered says nothing about single queries. */
    fun learn(asked: List<HybridQuery>, result: HybridSnapshot) {
        val silent = asked.filter { result.pidStatus[it.id] == HybridPoller.NO_RESPONSE }.map { it.id }
        val heard = asked.map { it.id } - silent.toSet()
        if (heard.none { result.pidStatus[it].orEmpty().startsWith("ok") }) return
        answered += heard
        heard.forEach(misses::remove)
        for (id in silent) if (id !in answered) {
            misses[id] = (misses[id] ?: 0) + 1
            triedMs[id] = now()
        }
    }

    private companion object {
        const val MAX_MISSES = 3
        const val RETRY_MS = 60_000L
    }
}
