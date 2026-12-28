package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfile

/**
 * Read-only diagnostic helpers: DTCs, readiness, distance since clear.
 * Never sends Mode 04 or UDS 14.
 */
class DiagnosticPoller(
    private val session: Elm327Session,
) {
    private val dtcs = DtcReader(session)

    suspend fun readDtcs(profile: VehicleProfile): DtcBundle = session.withBus { dtcs.readLocked(profile) }

    suspend fun readReadiness(): ReadinessDecoder.Status? = session.withBus {
        readReadinessLocked()
    }

    /** The car's own engine light. Null when no ECU answered. */
    suspend fun readLight(): Boolean? = session.withBus {
        session.restoreFunctional()
        ReadinessDecoder.lightOn(session.send("0101"))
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
}
