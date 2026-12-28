package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.elm.ElmText
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/** Polls SAE Mode 01 dashboard PIDs. A missing PID is recorded, not thrown. */
class DashboardPoller(
    private val session: Elm327Session,
) {
    /** The last reading got no finished reply. Extra readings wait then, because each could cost a whole timeout. */
    private var stalled = false

    /**
     * With a [drive] sampler, speed and pedal are read again after every slower
     * PID and handed to [onLive] straight away. With [followRpm] the engine speed
     * is read again too, so a live tach does not wait for the whole cycle. With both,
     * engine speed is read half as often, to keep speed and pedal quick.
     * [onSpeedRead] runs as each speed reply arrives, because later replies can be seconds late.
     */
    suspend fun poll(
        previous: Mode01Decoder.LiveSample = Mode01Decoder.LiveSample(),
        drive: DriveSampler? = null,
        followRpm: Boolean = false,
        onSpeedRead: () -> Unit = {},
        onLive: (Mode01Decoder.LiveSample) -> Unit = {},
    ): Mode01Decoder.LiveSample = session.withBus { pollLocked(previous, drive, followRpm, onSpeedRead, onLive) }

    /** Engine speed only, for the pause between two full cycles. A failed read never throws. */
    suspend fun pollRpm(previous: Mode01Decoder.LiveSample): Mode01Decoder.LiveSample = session.withBus {
        if (stalled) return@withBus previous
        try {
            // A typed command may have pointed the adapter at one ECU since the last cycle.
            session.restoreFunctional()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return@withBus Mode01Decoder.apply(previous, RPM, null)
        }
        Mode01Decoder.apply(previous, RPM, read(RPM))
    }

    private suspend fun pollLocked(
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        followRpm: Boolean,
        onSpeedRead: () -> Unit,
        onLive: (Mode01Decoder.LiveSample) -> Unit,
    ): Mode01Decoder.LiveSample {
        var sample = previous
        session.restoreFunctional()
        for ((index, pid) in Mode01Decoder.DASHBOARD_PIDS.withIndex()) {
            sample = Mode01Decoder.apply(sample, pid, read(pid))
            if (pid == SPEED) onSpeedRead()
            if (drive != null) sample = drive.sampleLocked(sample, onSpeedRead)
            val rpmDue = followRpm && !stalled && pid !in FAST_PIDS && (drive == null || index % 2 == 1)
            if (rpmDue) sample = Mode01Decoder.apply(sample, RPM, read(RPM))
            if (drive != null || followRpm) onLive(sample)
        }
        return sample
    }

    private suspend fun read(pid: Int): Double? {
        stalled = true
        val raw = try {
            session.send("01${dev.is300h.obd.elm.Fmt.hexByte(pid)}")
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Throwable) {
            return null
        }
        stalled = !raw.contains('>')
        if (ElmText.isNoData(raw) || raw.contains("TIMEOUT")) return null
        return Mode01Decoder.decodeFromRaw(pid, raw)
    }

    private companion object {
        const val RPM = 0x0C
        const val SPEED = 0x0D

        /** Engine speed and the reading right after it. Reading it again there would show nothing new. */
        val FAST_PIDS = setOf(RPM, SPEED)
    }
}
