package dev.is300h.obd.battery

/** The small 12 V battery, measured by the adapter itself before the car started to charge it. */
data class RestingVoltage(
    val timestampMs: Long,
    val profileId: String,
    val volts: Double,
    /** From the demo adapter. Never saved. */
    val demo: Boolean = false,
) {
    val band: RestBand get() = RestBand.of(volts)
}

/**
 * How full a resting lead-acid battery is, from its voltage. The adapter can be off by a few
 * tenths of a volt, so the bands are wide and the trend counts for more than one reading.
 */
enum class RestBand(val title: String, val meaning: String, val action: String) {
    GOOD("Good", "The battery is well charged.", "Nothing to do."),
    WEAK(
        "Getting low",
        "The battery is only about half to three quarters charged.",
        "Take a drive of half an hour or more. If it stays this low, have the battery tested.",
    ),
    LOW(
        "Low",
        "The battery is less than half charged. The car may soon not start.",
        "Charge it with a drive or a charger soon, and have it tested. Old batteries often fail in this state.",
    );

    companion object {
        /** From here on the car is charging, so the voltage says nothing about the battery at rest. */
        const val CHARGING_V = 13.0

        fun of(volts: Double): RestBand = when {
            volts >= 12.4 -> GOOD
            volts >= 12.1 -> WEAK
            else -> LOW
        }
    }
}

object RestingVoltageCodec {
    fun header() = "timestamp_ms,profile,volts"

    fun encode(reading: RestingVoltage) = "${reading.timestampMs},${reading.profileId},${reading.volts}"

    fun decode(line: String): RestingVoltage? {
        val parts = line.split(',')
        if (parts.size != 3) return null
        return RestingVoltage(parts[0].toLongOrNull() ?: return null, parts[1], parts[2].toDoubleOrNull() ?: return null)
    }
}
