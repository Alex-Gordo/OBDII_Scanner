package dev.is300h.obd.fuel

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

    fun yearlyCsv(trips: List<TripSummary>, year: Int, pricePerLiterIls: Double): String {
        val header = "trip_id,profile,started_ms,distance_km,fuel_l,price_ils_per_l,cost_ils,ev_distance_pct"
        val rows = trips.map { t ->
            val cost = t.fuelCostIls ?: (t.fuelLiters * pricePerLiterIls)
            listOf(
                t.id,
                t.profileId,
                t.startedMs,
                t.distanceKm,
                t.fuelLiters,
                pricePerLiterIls,
                cost,
                t.evDistancePct,
            ).joinToString(",")
        }
        val totalL = trips.sumOf { it.fuelLiters }
        val totalCost = totalL * pricePerLiterIls
        return (listOf("# year=$year price_placeholder_note=${FuelSettings.PLACEHOLDER_LABEL}", header) + rows +
            "TOTAL,,,,$totalL,$pricePerLiterIls,$totalCost,").joinToString("\n")
    }
}
