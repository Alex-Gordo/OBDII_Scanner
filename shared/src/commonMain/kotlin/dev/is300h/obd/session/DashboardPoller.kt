package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/** Polls SAE Mode 01 dashboard PIDs. A missing PID is recorded, not thrown. */
class DashboardPoller(
    private val session: Elm327Session,
) {
    suspend fun poll(previous: Mode01Decoder.LiveSample = Mode01Decoder.LiveSample()): Mode01Decoder.LiveSample =
        session.withBus { pollLocked(previous) }

    private suspend fun pollLocked(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample {
        var sample = previous
        session.restoreFunctional()
        for (pid in Mode01Decoder.DASHBOARD_PIDS) {
            val cmd = "01${dev.is300h.obd.elm.Fmt.hexByte(pid)}"
            val raw = try {
                session.send(cmd)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Throwable) {
                sample = Mode01Decoder.apply(sample, pid, null)
                continue
            }
            if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) {
                sample = Mode01Decoder.apply(sample, pid, null)
                continue
            }
            sample = Mode01Decoder.apply(sample, pid, Mode01Decoder.decodeFromRaw(pid, raw))
        }
        return sample
    }
}
