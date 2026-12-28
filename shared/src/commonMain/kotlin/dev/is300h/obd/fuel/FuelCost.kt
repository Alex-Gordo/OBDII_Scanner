package dev.is300h.obd.fuel

import dev.is300h.obd.elm.Fmt
import dev.is300h.obd.trip.TripSummary

/**
 * Fuel price is user-editable. Israel 95-octane is regulated monthly — this
 * default is a labelled placeholder, not a claim about the current pump price.
 */
data class FuelSettings(
    val pricePerLiterIls: Double = PLACEHOLDER_PRICE_ILS,
    val priceIsPlaceholder: Boolean = true,
) {
    companion object {
        const val PLACEHOLDER_PRICE_ILS = 7.00
        const val PLACEHOLDER_LABEL =
            "Placeholder ₪/L — edit to the current regulated 95-octane price. Not a live official value."
    }
}

data class FuelPeriodCost(
    val liters: Double,
    val costIls: Double,
    val tripCount: Int,
)

object FuelCost {
    fun tripCost(liters: Double, pricePerLiterIls: Double): Double = liters * pricePerLiterIls

    fun monthCost(trips: List<TripSummary>, yearMonthPrefix: String, pricePerLiterIls: Double): FuelPeriodCost {
        // yearMonthPrefix is unused when only epoch millis are stored; caller filters.
        val liters = trips.sumOf { it.fuelLiters }
        return FuelPeriodCost(liters, liters * pricePerLiterIls, trips.size)
    }

    /** What the trip's fuel cost, or null when the car did not report fuel. */
    fun cost(trip: TripSummary, pricePerLiterIls: Double): Double? =
        if (trip.fuelKnown) trip.fuelCostIls ?: tripCost(trip.fuelLiters, pricePerLiterIls) else null

    /**
     * One row per trip plus a total. A trip keeps the cost it was saved with, so
     * the price column shows that trip's price and the total is the sum of the rows.
     * [settings] prices only trips saved without a cost.
     */
    fun yearlyCsv(trips: List<TripSummary>, year: Int, settings: FuelSettings): String {
        val costs = trips.map { cost(it, settings.pricePerLiterIls) }
        val header = "trip_id,profile,started_ms,distance_km,fuel_l,price_ils_per_l,cost_ils,ev_distance_pct"
        val rows = trips.zip(costs) { t, cost ->
            val price = if (cost != null && t.fuelLiters > 0) cost / t.fuelLiters else settings.pricePerLiterIls
            listOf(
                t.id,
                t.profileId,
                t.startedMs,
                t.distanceKm,
                if (t.fuelKnown) t.fuelLiters else "",
                Fmt.fixed(price, 2),
                cost ?: "",
                t.evDistancePct,
            ).joinToString(",")
        }
        val totalL = trips.sumOf { it.fuelLiters }
        val note = if (settings.priceIsPlaceholder) " price_placeholder_note=${FuelSettings.PLACEHOLDER_LABEL}" else ""
        return (listOf("# year=$year$note", header) + rows + "TOTAL,,,,$totalL,,${costs.filterNotNull().sum()},").joinToString("\n")
    }
}
