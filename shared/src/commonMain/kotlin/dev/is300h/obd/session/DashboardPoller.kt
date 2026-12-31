package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.GroupedReply
import dev.is300h.obd.pid.Mode01Decoder
import kotlinx.coroutines.CancellationException

/** Polls SAE Mode 01 dashboard PIDs. A missing PID is recorded, not thrown. */
class DashboardPoller(
    private val session: Elm327Session,
    private val reader: StandardReader = StandardReader(session),
) {
    /** The last reading got no finished reply. Extra readings wait then, because each could cost a whole timeout. */
    private val stalled: Boolean get() = reader.stalled

    /** The adapter works, but the car answered none of the readings of the last full poll. */
    var carSilent = false
        private set

    /** The car answered at least one of them. Neither is true when the adapter got stuck first. */
    var carAnswered = false
        private set

    /**
     * Asks for several readings at once where the car allows it, with engine speed, speed, and
     * pedal in every request. Otherwise one at a time:
     *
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
        if (reader.groups) readGroup(listOf(RPM, SPEED), previous, null) {} else Mode01Decoder.apply(previous, RPM, read(RPM))
    }

    private suspend fun pollLocked(
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        followRpm: Boolean,
        onSpeedRead: () -> Unit,
        onLive: (Mode01Decoder.LiveSample) -> Unit,
    ): Mode01Decoder.LiveSample {
        session.restoreFunctional()
        val sample = if (reader.groups) {
            pollGroups(previous, drive, followRpm, onSpeedRead, onLive)
        } else {
            pollSingles(previous, drive, followRpm, onSpeedRead, onLive)
        }
        carAnswered = !sample.noResponse.containsAll(Mode01Decoder.DASHBOARD_PIDS)
        carSilent = !stalled && !carAnswered
        return sample
    }

    private suspend fun pollGroups(
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        followRpm: Boolean,
        onSpeedRead: () -> Unit,
        onLive: (Mode01Decoder.LiveSample) -> Unit,
    ): Mode01Decoder.LiveSample {
        val follows = drive != null || followRpm
        val everyTime = if (follows) FAST_PIDS + drive.pedal() else emptyList()
        var sample = previous
        for (slower in (Mode01Decoder.DASHBOARD_PIDS - everyTime.toSet()).chunked(GroupedReply.MOST - everyTime.size)) {
            sample = readGroup(everyTime + slower, sample, drive, onSpeedRead)
            if (follows) onLive(sample)
        }
        return sample
    }

    private suspend fun readGroup(
        pids: List<Int>,
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        onSpeedRead: () -> Unit,
    ): Mode01Decoder.LiveSample {
        var sample = previous
        var pedal: Double? = null
        reader.read(pids) { pid, value ->
            if (pid == Mode01Decoder.PEDAL_PID) pedal = value else sample = Mode01Decoder.apply(sample, pid, value)
            if (pid == SPEED) onSpeedRead()
        }
        if (Mode01Decoder.PEDAL_PID !in pids) return sample
        return drive?.withPedal(sample, pedal, answered = !stalled) ?: sample
    }

    private suspend fun pollSingles(
        previous: Mode01Decoder.LiveSample,
        drive: DriveSampler?,
        followRpm: Boolean,
        onSpeedRead: () -> Unit,
        onLive: (Mode01Decoder.LiveSample) -> Unit,
    ): Mode01Decoder.LiveSample {
        var sample = previous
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
        var read: Double? = null
        reader.read(listOf(pid)) { _, value -> read = value }
        return read
    }

    internal companion object {
        private const val RPM = 0x0C
        private const val SPEED = Mode01Decoder.SPEED_PID

        /** Engine speed and the reading right after it. Reading it again there would show nothing new. */
        val FAST_PIDS = listOf(RPM, SPEED)

        private fun DriveSampler?.pedal(): List<Int> = if (this?.asksPedal == true) listOf(Mode01Decoder.PEDAL_PID) else emptyList()
    }
}
