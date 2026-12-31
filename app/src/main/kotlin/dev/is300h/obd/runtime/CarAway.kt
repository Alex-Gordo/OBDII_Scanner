package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.CarSleep
import dev.is300h.obd.ui.withoutLiveReadings
import kotlinx.coroutines.flow.update

/** Notices that the car was switched off while the adapter stays connected, ends the trip, and waits for the car. */
internal class CarAway(private val core: RuntimeCore, private val session: Elm327Session, private val parts: PollParts) {
    private var silentCycles = 0

    /** When the car last answered. Null until it does. */
    private var heardAtMs: Long? = null

    /** Call once per cycle. Returns [silent]. */
    fun isSilent(silent: Boolean): Boolean {
        if (silent) {
            silentCycles++
        } else {
            silentCycles = 0
            heardAtMs = core.now()
        }
        return silent
    }

    /** "Test my car" listens for the car by itself, and must not miss the moment it wakes up. */
    suspend fun waitIfOff() {
        if (silentCycles < OFF_AFTER || parts.carTest.runs) return
        parts.health.stopUnfinished()
        parts.trips.finish(endedMs = heardAtMs)
        core.state.update { it.withoutLiveReadings().copy(carOff = true, status = "The car is off. Waiting until it is on again.") }
        CarSleep(session).waitUntilAwake()
        silentCycles = 0
        heardAtMs = null
        parts.trips.start()
        core.state.update { it.copy(carOff = false, status = "The car is on again.") }
    }

    private companion object {
        /** One missed round can be a bad moment. */
        const val OFF_AFTER = 3
    }
}
