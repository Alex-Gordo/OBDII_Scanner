package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/** Polls SAE Mode 01 dashboard PIDs. A missing PID is recorded, not thrown. */
class DashboardPoller(
    private val session: Elm327Session,
) {
    /**
     * With a [drive] sampler, speed and pedal are read again after every slower
     * PID and handed to [onDrive] straight away.
     */
    suspend fun poll(
        previous: Mode01Decoder.LiveSample = Mode01Decoder.LiveSample(),
        drive: DriveSampler? = null,
        onDrive: (Mode01Decoder.LiveSample) -> Unit = {},
    ): Mode01Decoder.LiveSample = session.withBus { pollLocked(previous, drive, onDrive) }

    private suspend fun pollLocked(
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        onDrive: (Mode01Decoder.LiveSample) -> Unit,
    ): Mode01Decoder.LiveSample {
        var sample = previous
        session.restoreFunctional()
        for (pid in Mode01Decoder.DASHBOARD_PIDS) {
            sample = Mode01Decoder.apply(sample, pid, read(pid))
            if (drive != null) {
                sample = drive.sampleLocked(sample)
                onDrive(sample)
            }
        }
        return sample
    }

    private suspend fun read(pid: Int): Double? {
        val raw = try {
            session.send("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return null
        }
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) return null
        return Mode01Decoder.decodeFromRaw(pid, raw)
    }
}
