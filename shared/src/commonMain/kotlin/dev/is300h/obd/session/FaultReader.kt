package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.faults.FreezeFrame
import dev.is300h.obd.faults.FreezeFrameDecoder
import dev.is300h.obd.faults.faultsFrom
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.ReadinessDecoder
import dev.is300h.obd.vehicle.VehicleProfile

/**
 * Reads everything behind the engine light: Mode 01, 02, 03, 07, 0A, and Toyota 13. Reads only.
 * Brakes and airbags are only asked when [read] is told that the car is parked.
 * It lets go of the adapter between the parts, so the live readings go on.
 */
class FaultReader(private val session: Elm327Session) {
    private val diagnostics = DiagnosticPoller(session)

    suspend fun read(profile: VehicleProfile, nowMs: Long, demo: Boolean, parked: Boolean = true): FaultReport {
        val status = ask("0101")
        val codes = diagnostics.readDtcs(profile)
        return FaultReport(
            timestampMs = nowMs,
            carName = profile.displayName,
            lightOn = ReadinessDecoder.lightOn(status),
            faults = faultsFrom(codes.all),
            incomplete = codes.incomplete.isNotEmpty(),
            frames = readFrames(),
            readiness = ReadinessDecoder.decodeFromRaw(status),
            kmWithLight = number(0x21),
            kmSinceClear = number(0x31),
            warmUpsSinceClear = number(0x30),
            modules = if (parked && profile.hybridSupported) ModuleReader(session).read() else emptyList(),
            notParked = !parked && profile.hybridSupported,
            demo = demo,
        )
    }

    private suspend fun readFrames(): List<FreezeFrame> {
        var frames = FreezeFrameDecoder.causes(ask(FreezeFrameDecoder.request(0x02)))
        if (frames.isEmpty()) return frames
        for (pid in FreezeFrameDecoder.PIDS) {
            frames = FreezeFrameDecoder.add(frames, pid, ask(FreezeFrameDecoder.request(pid)))
        }
        return frames
    }

    private suspend fun number(pid: Int): Int? =
        Mode01Decoder.decodeFromRaw(pid, ask("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}"))?.toInt()

    /** The reply of every ECU, or an empty text without one. */
    private suspend fun ask(request: String): String = session.withBus {
        session.restoreFunctional()
        session.send(request).takeUnless { ElmText.isNoData(it) || it.contains("TIMEOUT") }.orEmpty()
    }
}
