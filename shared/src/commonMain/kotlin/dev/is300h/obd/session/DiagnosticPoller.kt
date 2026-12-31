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
    private val reader: StandardReader = StandardReader(session),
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

    /**
     * With [follow], engine speed and speed come along in the same request, if the car allows that.
     * [onSpeedRead] runs as the speed arrives.
     */
    suspend fun pollTripPids(
        previous: Mode01Decoder.LiveSample,
        follow: Boolean = false,
        onSpeedRead: () -> Unit = {},
    ): Mode01Decoder.LiveSample = session.withBus {
        session.restoreFunctional()
        var sample = previous
        val along = if (follow && reader.faster && reader.groups) DashboardPoller.FAST_PIDS else emptyList()
        reader.read(along + Mode01Decoder.TRIP_PIDS) { pid, value ->
            sample = Mode01Decoder.apply(sample, pid, value)
            if (pid == Mode01Decoder.SPEED_PID) onSpeedRead()
        }
        sample
    }
}
