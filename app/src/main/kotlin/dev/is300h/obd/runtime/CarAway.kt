package dev.is300h.obd.runtime

import dev.is300h.obd.battery.RestBand
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.AdapterVoltage
import dev.is300h.obd.session.CarSleep
import dev.is300h.obd.ui.withoutLiveReadings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.update

/** Notices that the car was switched off while the adapter stays connected, ends the trip, and waits for the car. */
internal class CarAway(private val core: RuntimeCore, private val session: Elm327Session, private val parts: PollParts) {
    private var silentCycles = 0
    private var silentSinceMs = 0L

    /** When the car last answered. Null until it does. */
    private var heardAtMs: Long? = null

    /** Call once per cycle. A stuck adapter is neither [answered] nor [silent], because it says nothing about the car. */
    fun note(answered: Boolean, silent: Boolean) {
        if (answered) {
            silentCycles = 0
            heardAtMs = core.now()
        } else if (silent && silentCycles++ == 0) {
            silentSinceMs = core.now()
        }
    }

    /** "Test my car" listens for the car by itself, and must not miss the moment it wakes up. */
    suspend fun waitIfOff() {
        if (parts.carTest.runs || !isOff()) return
        parts.health.stopUnfinished()
        parts.trips.finish(endedMs = heardAtMs)
        core.keeper.carWentOff()
        core.state.update { it.withoutLiveReadings().copy(carOff = true, status = "The car is off. Waiting until it is on again.") }
        CarSleep(session).waitUntilAwake()
        silentCycles = 0
        heardAtMs = null
        parts.trips.start()
        core.state.update { it.copy(carOff = false, status = "The car is on again.") }
    }

    /** A moving car can be silent for a few seconds. While its 12 V system is being charged, it is on. */
    private suspend fun isOff(): Boolean {
        val silentMs = core.now() - silentSinceMs
        if (silentCycles < OFF_CYCLES || silentMs < OFF_AFTER_MS) return false
        return silentMs >= OFF_ANYWAY_MS || !isCharging()
    }

    private suspend fun isCharging(): Boolean = try {
        (AdapterVoltage.read(session) ?: 0.0) >= RestBand.CHARGING_V
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Throwable) {
        // The link has a problem, which is noticed elsewhere.
        true
    }

    private companion object {
        const val OFF_CYCLES = 3
        const val OFF_AFTER_MS = 10_000L

        /** The voltage can stay high for a while after a drive, or because of a charger. */
        const val OFF_ANYWAY_MS = 60_000L
    }
}
