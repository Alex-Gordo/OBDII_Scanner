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

    val runs: Boolean get() = trip != null

    fun start() {
        trip = TripTracker("trip_${now()}", _state.value.profile.id, now())
    }

    fun add(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot, packIsNew: Boolean = true) {
        trip?.add(TripTracker.sampleFrom(now(), live, hybrid, packIsNew))
    }

    fun showLive() =
        _state.update { it.copy(tripLive = trip?.snapshot(now(), store.fuelSettings().pricePerLiterIls)) }

    fun finish() {
        val tracker = trip ?: return
        val summary = tracker.snapshot(now(), store.fuelSettings().pricePerLiterIls)
        if (summary.durationMs > 5_000) {
            if (!core.link.isDemo) store.saveTrip(summary)
            _state.update { it.copy(trips = store.loadTrips(), lastTrip = summary) }
        }
        trip = null
    }
}
