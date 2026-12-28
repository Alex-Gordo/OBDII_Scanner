package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.vehicle.VehicleProfile
import kotlinx.coroutines.CancellationException

/** Reads trouble codes for a caller that already holds the bus. Never sends Mode 04 or UDS 14. */
internal class DtcReader(private val session: Elm327Session) {
    suspend fun readLocked(profile: VehicleProfile): DtcBundle {
        session.restoreFunctional()
        val stored = readKind("03", DtcDecoder.Kind.STORED, "mode03")
        val pending = readKind("07", DtcDecoder.Kind.PENDING, "mode07")
        val permanent = readKind("0A", DtcDecoder.Kind.PERMANENT, "mode0A")
        val toyota = if (profile.hybridSupported) readToyotaEnhanced() else NO_CODES
        val all = mapOf(
            DtcDecoder.Kind.STORED to stored,
            DtcDecoder.Kind.PENDING to pending,
            DtcDecoder.Kind.PERMANENT to permanent,
            DtcDecoder.Kind.TOYOTA_ENHANCED to toyota,
        )
        return DtcBundle(
            stored = stored.codes,
            pending = pending.codes,
            permanent = permanent.codes,
            toyota = toyota.codes,
            incomplete = all.filterValues { !it.complete }.keys,
            silent = all.filterValues { !it.answered }.keys,
        )
    }

    private suspend fun readKind(cmd: String, kind: DtcDecoder.Kind, source: String): DtcDecoder.Reading =
        decode(session.send(cmd, timeoutMs = 6_000), kind, source, "7E8")

    private fun decode(raw: String, kind: DtcDecoder.Kind, source: String, canId: String): DtcDecoder.Reading {
        // The adapter never answered or never reached the car. That is not "no codes".
        if (raw.contains("TIMEOUT") || raw.uppercase().contains("UNABLE TO CONNECT")) return NOT_READ
        val reading = if (ElmText.isNoData(raw)) SILENT else DtcDecoder.decodeFromRaw(raw, kind, source, canId)
        // Every car must answer 03 and 07, also without codes. Silence there is a missed answer.
        if (!reading.answered && kind in ALWAYS_ANSWERED) return NOT_READ
        // No prompt means the session timed out while the reply was still arriving.
        return if (raw.contains('>')) reading else reading.copy(complete = false)
    }

    /**
     * Toyota Mode 13 on the hybrid ECU is community-documented on some Prius /
     * Lexus lists. Unverified here; empty means no response, not "no faults".
     */
    private suspend fun readToyotaEnhanced(): DtcDecoder.Reading {
        return try {
            session.selectEcu("7E2", "7EA")
            val raw = session.send("13", timeoutMs = 5_000)
            session.restoreFunctional()
            decode(raw, DtcDecoder.Kind.TOYOTA_ENHANCED, "toyota13", "7EA")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            try {
                session.restoreFunctional()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
            }
            NOT_READ
        }
    }

    private companion object {
        val NO_CODES = DtcDecoder.Reading(emptyList(), complete = true)
        val NOT_READ = DtcDecoder.Reading(emptyList(), complete = false, answered = false)
        val SILENT = DtcDecoder.Reading(emptyList(), complete = true, answered = false)
        val ALWAYS_ANSWERED = setOf(DtcDecoder.Kind.STORED, DtcDecoder.Kind.PENDING)
    }
}
