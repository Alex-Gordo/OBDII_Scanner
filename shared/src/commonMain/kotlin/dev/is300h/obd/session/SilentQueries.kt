package dev.is300h.obd.session

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.vehicle.HybridQuery

/**
 * Remembers which hybrid queries this car never answers. The lists come from other owners, so some do not fit,
 * and each silent one costs the adapter's whole waiting time. One instance belongs to one connection.
 */
class SilentQueries {
    private val misses = mutableMapOf<String, Int>()
    private val answered = mutableSetOf<String>()
    private var polls = 0

    /** What to ask in this poll. Now and then that is everything, because a control unit can wake up late. */
    fun worthAsking(queries: List<HybridQuery>): List<HybridQuery> {
        polls++
        if (polls % RETRY_EVERY == 0) return queries
        return queries.filter { (misses[it.id] ?: 0) < MAX_MISSES }
    }

    /** A poll in which nothing answered says nothing about single queries. */
    fun learn(asked: List<HybridQuery>, result: HybridSnapshot) {
        val silent = asked.filter { result.pidStatus[it.id] == HybridPoller.NO_RESPONSE }.map { it.id }
        val heard = asked.map { it.id } - silent.toSet()
        if (heard.none { result.pidStatus[it].orEmpty().startsWith("ok") }) return
        answered += heard
        heard.forEach(misses::remove)
        for (id in silent) if (id !in answered) misses[id] = (misses[id] ?: 0) + 1
    }

    private companion object {
        const val MAX_MISSES = 3
        const val RETRY_EVERY = 30
    }
}
