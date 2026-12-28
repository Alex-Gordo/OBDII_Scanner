package dev.is300h.obd.battery

import dev.is300h.obd.elm.Fmt

/** Whether a car's battery loses strength over weeks. */
object RestingTrend {
    private const val GROUP = 3
    private const val FALLING_V = 0.2

    /** Compares the last three readings with the first three. Null while there are fewer than six. */
    fun changeV(history: List<RestingVoltage>): Double? {
        if (history.size < 2 * GROUP) return null
        val volts = history.sortedBy { it.timestampMs }.map { it.volts }
        return median(volts.takeLast(GROUP)) - median(volts.take(GROUP))
    }

    fun describe(history: List<RestingVoltage>): String {
        val change = changeV(history)
            ?: return "The trend shows after ${2 * GROUP} readings. So far there are ${history.size}."
        return if (change <= -FALLING_V) {
            "Falling: ${Fmt.fixed(-change, 1)} V lower than at first. The battery may be wearing out, so have it tested."
        } else {
            "Steady. No sign that the battery is wearing out."
        }
    }

    private fun median(values: List<Double>): Double = values.sorted()[values.size / 2]
}
