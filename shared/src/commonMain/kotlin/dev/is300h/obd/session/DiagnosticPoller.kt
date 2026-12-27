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
        val toyota = if (profile.hybridSupported) readToyotaEnhanced() else emptyList()
        return DtcBundle(stored, pending, permanent, toyota)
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

    private suspend fun readKind(cmd: String, kind: DtcDecoder.Kind, source: String): List<DtcDecoder.Dtc> {
        val raw = session.send(cmd, timeoutMs = 6_000)
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) return emptyList()
        return DtcDecoder.decodeFromRaw(raw, kind, source)
    }

    /**
     * Toyota Mode 13 on the hybrid ECU is community-documented on some Prius /
     * Lexus lists. Unverified here; empty means no response, not "no faults".
     */
    private suspend fun readToyotaEnhanced(): List<DtcDecoder.Dtc> {
        return try {
            session.selectEcu("7E2", "7EA")
            val raw = session.send("13", timeoutMs = 5_000)
            session.restoreFunctional()
            if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) emptyList()
            else DtcDecoder.decodeFromRaw(raw, DtcDecoder.Kind.TOYOTA_ENHANCED, "toyota13", "7EA")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            try {
                session.restoreFunctional()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
            }
            emptyList()
        }
    }
}

data class DtcBundle(
    val stored: List<DtcDecoder.Dtc>,
    val pending: List<DtcDecoder.Dtc>,
    val permanent: List<DtcDecoder.Dtc>,
    val toyota: List<DtcDecoder.Dtc>,
) {
    val all: List<DtcDecoder.Dtc> get() = stored + pending + permanent + toyota
}
