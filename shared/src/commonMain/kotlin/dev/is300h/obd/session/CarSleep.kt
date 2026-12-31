package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/**
 * Waits for a car that was switched off while the adapter stays connected. It watches the voltage at the plug,
 * which the adapter measures by itself, and asks the car only now and then, so that the car can go to sleep.
 * Switching the car on moves the voltage, and then it is asked at once.
 */
class CarSleep(private val session: Elm327Session) {
    /** Returns when the car answers again. */
    suspend fun waitUntilAwake() {
        var waitedMs = 0L
        // The first question comes soon, in case the car was only quiet for a moment.
        var sinceAskedMs = ASK_SOON_MS
        var resting: Double? = null
        while (true) {
            delay(LOOK_MS)
            waitedMs += LOOK_MS
            sinceAskedMs += LOOK_MS
            val volts = attempt { AdapterVoltage.read(session) }
            if (resting == null) resting = volts
            val moved = volts != null && resting != null && abs(volts - resting) >= MOVED_V
            if (!moved && sinceAskedMs < if (waitedMs < SOON_MS) ASK_SOON_MS else ASK_LATER_MS) continue
            sinceAskedMs = 0
            if (attempt { answers() } == true) return
            resting = volts ?: resting
        }
    }

    /** Engine speed, because every car has it. A car in READY says 0 with the engine off. */
    private suspend fun answers(): Boolean = session.withBus {
        session.restoreFunctional()
        Mode01Decoder.decodeFromRaw(RPM, session.send("010C")) != null
    }

    /** Null for a failed question. A lost link is noticed elsewhere, and ends the wait. */
    private suspend fun <T> attempt(ask: suspend () -> T): T? = try {
        ask()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        null
    }

    companion object {
        const val LOOK_MS = 2_000L
        const val ASK_SOON_MS = 6_000L
        const val ASK_LATER_MS = 30_000L

        /** A short stop, such as for fuel, is over by then. */
        const val SOON_MS = 5 * 60_000L

        /** The adapter reads in steps of 0.1 V, so one step can be noise. */
        const val MOVED_V = 0.15
        private const val RPM = 0x0C
    }
}
