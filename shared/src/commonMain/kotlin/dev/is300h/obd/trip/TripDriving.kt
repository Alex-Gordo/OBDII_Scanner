package dev.is300h.obd.trip

/** How the car was driven during a trip. Trips saved by older versions do not have it. */
data class TripDriving(
    val movingMs: Long,
    /** At 0 km/h with the car answering, such as at a red light. */
    val standingMs: Long,
    val topSpeedKmh: Int,
    /** Strongest speed-up and slow-down, in km/h per second, averaged over about three seconds. */
    val hardestAccel: Double?,
    val hardestBrake: Double?,
    /** The car's own counter, km since its codes were cleared. It also runs when the app is not connected. */
    val counterStartKm: Int?,
    val counterEndKm: Int?,
) {
    internal fun encode(): List<String> = listOf(
        movingMs, standingMs, topSpeedKmh, hardestAccel?.let(::rounded), hardestBrake?.let(::rounded), counterStartKm, counterEndKm,
    ).map { it?.toString() ?: "" }

    internal companion object {
        const val HEADER = "moving_ms,standing_ms,top_speed_kmh,hardest_accel_kmh_s,hardest_brake_kmh_s,counter_start_km,counter_end_km"

        fun decode(cells: List<String>): TripDriving? {
            if (cells.size < 7) return null
            return TripDriving(
                movingMs = cells[0].toLongOrNull() ?: return null,
                standingMs = cells[1].toLongOrNull() ?: return null,
                topSpeedKmh = cells[2].toIntOrNull() ?: return null,
                hardestAccel = cells[3].toDoubleOrNull(),
                hardestBrake = cells[4].toDoubleOrNull(),
                counterStartKm = cells[5].toIntOrNull(),
                counterEndKm = cells[6].toIntOrNull(),
            )
        }

        private fun rounded(v: Double) = kotlin.math.round(v * 100.0) / 100.0
    }
}
