package dev.is300h.obd.runtime

import dev.is300h.obd.fuel.FuelCost
import dev.is300h.obd.trip.TripCodec
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.flow.update

/** Fuel and EV texts made from the saved trips. */
internal class TripReports(core: RuntimeCore) {
    private val store = core.store
    private val _state = core.state

    fun exportYearlyFuel(): File {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val trips = store.loadTrips().filter {
            val cal = Calendar.getInstance().apply { timeInMillis = it.startedMs }
            cal.get(Calendar.YEAR) == year
        }
        val csv = FuelCost.yearlyCsv(trips, year, store.fuelSettings())
        val file = store.writeExport("fuel_$year.csv", csv)
        _state.update { it.copy(lastLog = file, lastLogMime = "text/csv", trips = store.loadTrips()) }
        return file
    }

    fun weeklyTrendText(): String {
        val trend = TripCodec.weeklyTrend(_state.value.trips)
        if (trend.isEmpty()) return "No trips yet."
        return trend.joinToString("\n") { (week, ev) -> "Week $week: EV distance ${"%.1f".format(ev)}%" }
    }

    fun monthFuelText(): String {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR)
        // From memory: the trip screen calls this on every redraw.
        val trips = _state.value.trips.filter {
            val c = Calendar.getInstance().apply { timeInMillis = it.startedMs }
            c.get(Calendar.MONTH) == month && c.get(Calendar.YEAR) == year
        }
        val price = store.fuelSettings().pricePerLiterIls
        val known = trips.filter { it.fuelKnown }
        if (known.isEmpty() && trips.isNotEmpty()) return "This month: fuel unknown, the car did not report it"
        val liters = known.sumOf { it.fuelLiters }
        val cost = liters * price
        val placeholder = if (store.fuelSettings().priceIsPlaceholder) " (placeholder price)" else ""
        return "This month: ${"%.2f".format(liters)} L · ₪${"%.2f".format(cost)}$placeholder"
    }
}
