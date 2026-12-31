package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.elm.Hex
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.ToyotaHybridDecoder
import dev.is300h.obd.vehicle.HybridQuery
import dev.is300h.obd.vehicle.VehicleProfile
import kotlinx.coroutines.CancellationException

/**
 * Runs a profile's hybrid queries and degrades per PID.
 *
 * A timeout, NO DATA, or unexpected header becomes a status string. The rest of
 * the snapshot is still returned so the UI never crashes on a silent ECU.
 */
class HybridPoller(
    private val session: Elm327Session,
    private val profile: VehicleProfile,
    private val silent: SilentQueries? = null,
) {
    /**
     * Without [includePowertrain], only the powertrain readings that alerts depend on are read.
     * With [slowFrom], readings that change slowly are taken from that snapshot instead of the car.
     */
    suspend fun poll(includePowertrain: Boolean = true, slowFrom: HybridSnapshot? = null): HybridSnapshot = session.withBus {
        val chosen = profile.hybridQueries +
            profile.powertrainQueries.filter { includePowertrain || it.decoder in SlowReadings.WATCHED }
        // Every change of ECU costs five commands, so each ECU gets all its questions in one go.
        val all = chosen.groupBy { it.requestHeader }.values.flatten()
        if (slowFrom == null) return@withBus pollLocked(all)
        val (slow, fast) = all.partition { it.decoder in SlowReadings.DECODERS }
        SlowReadings.keep(pollLocked(fast), slowFrom, slow.map { it.id }, all.map { it.id })
    }

    /** Leaves out what this car never answers, but still lists it as silent. */
    private suspend fun pollLocked(queries: List<HybridQuery>): HybridSnapshot {
        val asked = silent?.worthAsking(queries) ?: queries
        val read = ask(asked)
        silent?.learn(asked, read)
        if (asked.size == queries.size) return read
        // The status list keeps the order of the profile.
        return read.copy(pidStatus = queries.associate { it.id to (read.pidStatus[it.id] ?: NO_RESPONSE) })
    }

    private suspend fun ask(queries: List<HybridQuery>): HybridSnapshot {
        if (!profile.hybridSupported) {
            return HybridSnapshot(notes = listOf("This profile has no hybrid battery PIDs."))
        }
        var snap = HybridSnapshot(notes = profile.notes)
        var currentHeader: String? = null
        try {
            for (query in queries) {
                if (currentHeader != query.requestHeader) {
                    session.selectEcu(query.requestHeader, query.responseHeader)
                    currentHeader = query.requestHeader
                }
                snap = snap.merge(runQuery(query))
            }
        } finally {
            try {
                session.restoreFunctional()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
            }
        }
        return snap
    }

    private suspend fun runQuery(query: HybridQuery): HybridSnapshot {
        val raw = try {
            session.send(query.request, timeoutMs = if (profile.hasCentralGateway) 6_000 else 4_000)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Throwable) {
            return HybridSnapshot(
                pidStatus = mapOf(query.id to "error: ${t.message}"),
                raw = mapOf(query.id to t.message.orEmpty()),
            )
        }
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) {
            return HybridSnapshot(
                pidStatus = mapOf(query.id to NO_RESPONSE),
                raw = mapOf(query.id to raw),
            )
        }
        return decode(query, raw).copy(raw = mapOf(query.id to raw))
    }

    private fun decode(query: HybridQuery, raw: String): HybridSnapshot {
        val requestBytes = Hex.parseBytes(query.request)
        val sid = requestBytes[0].toInt() and 0xFF
        val positive = sid + 0x40
        val pidBytes = requestBytes.copyOfRange(1, requestBytes.size)
        val payload = ToyotaHybridDecoder.payloadFromRaw(
            raw = raw,
            positiveSid = positive,
            pidBytes = pidBytes,
            preferCanId = query.responseHeader,
            request = query.request,
        )
        if (payload == null) {
            return HybridSnapshot(pidStatus = mapOf(query.id to NO_RESPONSE))
        }
        return HybridQueryDecoder.decode(query, payload, profile.blockStyle)
    }

    internal companion object {
        const val NO_RESPONSE = "no response"
    }
}
