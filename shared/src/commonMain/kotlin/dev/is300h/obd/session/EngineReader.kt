package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.sensors.EngineRead
import dev.is300h.obd.sensors.SensorScan
import kotlinx.coroutines.CancellationException

/**
 * Reads a car's extra engine values, a few in each round. Reads only.
 * A request that never got an answer is not repeated, so a car without these values loses little time.
 */
class EngineReader(private val session: Elm327Session) {
    private val answered = mutableSetOf<String>()
    private var next = 0

    suspend fun read(reads: List<EngineRead>, previous: SensorScan, count: Int = PER_ROUND): SensorScan {
        val useful = reads.filter { it.request !in previous.engine || it.request in answered }
        if (useful.isEmpty()) return previous
        val values = previous.engine.toMutableMap()
        session.withBus {
            try {
                try {
                    ask(useful, count, values)
                } finally {
                    session.restoreFunctional()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                // One failed reading must not end the whole poll cycle.
            }
        }
        return previous.copy(engine = values)
    }

    private suspend fun ask(useful: List<EngineRead>, count: Int, values: MutableMap<String, List<Double>?>) {
        session.selectEcu(EngineRead.REQUEST_ID, EngineRead.REPLY_ID)
        repeat(minOf(count, useful.size)) {
            val read = useful[next++ % useful.size]
            // An old value must not look new, and a stuck adapter says nothing about the car, so that request is asked again.
            values -= read.request
            val raw = session.send(read.request)
            // Without the prompt each further question could cost a whole timeout.
            if ('>' !in raw) return
            values[read.request] = read.decode(raw)?.also { answered += read.request }
        }
    }

    private companion object {
        const val PER_ROUND = 3
    }
}
