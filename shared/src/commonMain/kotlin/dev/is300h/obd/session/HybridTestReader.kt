package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.hybridtest.HYBRID_PROBES
import dev.is300h.obd.hybridtest.HybridProbe
import dev.is300h.obd.hybridtest.HybridTestReport
import dev.is300h.obd.hybridtest.HybridTestStop
import dev.is300h.obd.hybridtest.ProbeResult
import dev.is300h.obd.pid.Mode01Decoder

/**
 * Asks once for every hybrid reading in [HYBRID_PROBES] and notes what comes back. Reads only.
 * It checks the speed before every few questions, and stops unless the car stands still.
 * It lets go of the adapter in between, so the live readings go on.
 */
class HybridTestReader(private val session: Elm327Session) {
    /** [onProgress] gets the number of questions done and the number of all questions. */
    suspend fun read(carName: String, nowMs: Long, demo: Boolean, onProgress: (Int, Int) -> Unit = { _, _ -> }): HybridTestReport {
        val results = mutableListOf<ProbeResult>()
        var stop: HybridTestStop? = null
        val rounds = HYBRID_PROBES.groupBy { it.unit }.values.flatMap { it.chunked(PER_ROUND) }
        for (round in rounds) {
            // The demo car always drives.
            stop = session.withBus { (if (demo) null else notParked()) ?: ask(round, results) }
            onProgress(results.size, HYBRID_PROBES.size)
            if (stop != null) break
        }
        return HybridTestReport(nowMs, carName, results, HYBRID_PROBES.size, stop, demo)
    }

    private suspend fun notParked(): HybridTestStop? {
        session.restoreFunctional()
        val raw = session.send("010D")
        val speed = Mode01Decoder.decodeFromRaw(SPEED, raw)
        return when {
            '>' !in raw -> HybridTestStop.ADAPTER
            speed == null -> HybridTestStop.NO_SPEED
            speed > 0.0 -> HybridTestStop.MOVING
            else -> null
        }
    }

    private suspend fun ask(round: List<HybridProbe>, results: MutableList<ProbeResult>): HybridTestStop? {
        val unit = round.first().unit
        try {
            session.selectEcu(unit.requestId, unit.replyId)
            for (probe in round) {
                val raw = session.send(probe.request)
                results += ProbeResult.of(probe, raw)
                // Without the prompt the adapter is stuck, and each further question could cost a whole timeout.
                if ('>' !in raw) return HybridTestStop.ADAPTER
            }
            return null
        } finally {
            session.restoreFunctional()
        }
    }

    private companion object {
        const val PER_ROUND = 4
        const val SPEED = 0x0D
    }
}
