package dev.is300h.obd.runtime

import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.trip.TripTracker
import kotlinx.coroutines.flow.update

/** The trip that is being recorded. It starts and ends with the connection. */
internal class TripControl(private val core: RuntimeCore) {
    private val store = core.store
    private val now = core.now
    private val _state = core.state
    private var trip: TripTracker? = null
    private var savedMs = 0L

    val runs: Boolean get() = trip != null

    fun start() {
        trip = TripTracker("trip_${now()}", _state.value.profile.id, now())
        savedMs = now()
    }

    fun add(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot, packIsNew: Boolean = true, speedAtMs: Long = now()) {
        trip?.add(TripTracker.sampleFrom(now(), live, hybrid, packIsNew, speedAtMs))
        saveSoFar()
    }

    /** Android can end the app without closing the connection. Then at most the last minute is lost. */
    private fun saveSoFar() {
        val tracker = trip ?: return
        if (core.link.isDemo || now() - savedMs < SAVE_EVERY_MS) return
        savedMs = now()
        // A full disk must not stop the live readings.
        runCatching { store.saveRunningTrip(tracker.snapshot(now(), store.fuelSettings().pricePerLiterIls)) }
    }

    fun showLive() =
        _state.update { it.copy(tripLive = trip?.snapshot(now(), store.fuelSettings().pricePerLiterIls)) }

    /** The trip ended when the car last answered. Without any answer (null) there was no trip. */
    fun finish(endedMs: Long? = now()) {
        val tracker = trip ?: return
        if (endedMs == null) {
            trip = null
            store.dropRunningTrip()
            return
        }
        val summary = tracker.snapshot(endedMs, store.fuelSettings().pricePerLiterIls)
        if (summary.durationMs > 5_000) {
            if (!core.link.isDemo) store.saveTrip(summary)
            _state.update { it.copy(trips = store.loadTrips(), lastTrip = summary) }
        }
        trip = null
    }

    private companion object {
        const val SAVE_EVERY_MS = 60_000L
    }
}
