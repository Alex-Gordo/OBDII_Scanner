package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfile
import kotlinx.coroutines.CancellationException

/**
 * Read-only diagnostic helpers: DTCs, readiness, distance since clear.
 * Never sends Mode 04 or UDS 14.
 */
class DiagnosticPoller(
    private val session: Elm327Session,
) {
    suspend fun readDtcs(profile: VehicleProfile): DtcBundle = session.withBus {
        readDtcsLocked(profile)
    }

    private suspend fun readDtcsLocked(profile: VehicleProfile): DtcBundle {
        session.restoreFunctional()
        val stored = readKind("03", DtcDecoder.Kind.STORED, "mode03")
        val pending = readKind("07", DtcDecoder.Kind.PENDING, "mode07")
        val permanent = readKind("0A", DtcDecoder.Kind.PERMANENT, "mode0A")
        val toyota = if (profile.hybridSupported) readToyotaEnhanced() else NO_CODES
        return DtcBundle(
            stored = stored.codes,
            pending = pending.codes,
            permanent = permanent.codes,
            toyota = toyota.codes,
            incomplete = buildSet {
                if (!stored.complete) add(DtcDecoder.Kind.STORED)
                if (!pending.complete) add(DtcDecoder.Kind.PENDING)
                if (!permanent.complete) add(DtcDecoder.Kind.PERMANENT)
                if (!toyota.complete) add(DtcDecoder.Kind.TOYOTA_ENHANCED)
            },
        )
    }

    suspend fun readReadiness(): ReadinessDecoder.Status? = session.withBus {
        readReadinessLocked()
    }

    private suspend fun readReadinessLocked(): ReadinessDecoder.Status? {
        session.restoreFunctional()
        val raw = session.send("0101")
        if (ElmText.isNoData(raw)) return null
        return ReadinessDecoder.decodeFromRaw(raw)
    }

    suspend fun readDistanceSinceClear(): Int? = session.withBus {
        readDistanceSinceClearLocked()
    }

    private suspend fun readDistanceSinceClearLocked(): Int? {
        session.restoreFunctional()
        val raw = session.send("0131")
        if (ElmText.isNoData(raw)) return null
        return Mode01Decoder.decodeFromRaw(0x31, raw)?.toInt()
    }

    suspend fun pollTripPids(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample = session.withBus {
        pollTripPidsLocked(previous)
    }

    private suspend fun pollTripPidsLocked(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample {
        var sample = previous
        session.restoreFunctional()
        for (pid in Mode01Decoder.TRIP_PIDS) {
            val raw = session.send("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}")
            sample = if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) {
                Mode01Decoder.apply(sample, pid, null)
            } else {
                Mode01Decoder.apply(sample, pid, Mode01Decoder.decodeFromRaw(pid, raw))
            }
        }
        return sample
    }

    private suspend fun readKind(cmd: String, kind: DtcDecoder.Kind, source: String): DtcDecoder.Reading =
        decode(session.send(cmd, timeoutMs = 6_000), kind, source, "7E8")

    private fun decode(raw: String, kind: DtcDecoder.Kind, source: String, canId: String): DtcDecoder.Reading {
        // The adapter never answered or never reached the car. That is not "no codes".
        if (raw.contains("TIMEOUT") || raw.uppercase().contains("UNABLE TO CONNECT")) return NOT_READ
        if (ElmText.isNoData(raw)) return NO_CODES
        val reading = DtcDecoder.decodeFromRaw(raw, kind, source, canId)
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
        val NOT_READ = DtcDecoder.Reading(emptyList(), complete = false)
    }
}

data class DtcBundle(
    val stored: List<DtcDecoder.Dtc>,
    val pending: List<DtcDecoder.Dtc>,
    val permanent: List<DtcDecoder.Dtc>,
    val toyota: List<DtcDecoder.Dtc>,
    /** Kinds whose reply was cut short. Their lists may be missing codes. */
    val incomplete: Set<DtcDecoder.Kind> = emptySet(),
) {
    val all: List<DtcDecoder.Dtc> get() = stored + pending + permanent + toyota

    /**
     * Codes known after this read. A cut reply cannot prove that a code went away,
     * so earlier codes of that kind are kept instead of dropping and re-alerting.
     */
    fun knownCodes(previous: List<DtcDecoder.Dtc>): List<DtcDecoder.Dtc> =
        (all + previous.filter { it.kind in incomplete }).distinctBy { it.code + it.kind }
}
