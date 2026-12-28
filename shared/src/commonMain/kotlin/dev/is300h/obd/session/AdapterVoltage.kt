package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session

/**
 * The voltage at the diagnostic plug, measured by the adapter (ATRV). The question never
 * reaches the car, so it also works while the car is switched off.
 */
object AdapterVoltage {
    private val VOLTS = Regex("""(\d{1,2}\.\d{1,2})\s*V""", RegexOption.IGNORE_CASE)

    suspend fun read(session: Elm327Session): Double? = parse(session.withBus { session.send("ATRV") })

    /** Null for anything a 12 V system cannot have, such as the 0.0 V of an adapter that cannot measure. */
    fun parse(raw: String): Double? =
        VOLTS.find(raw)?.groupValues?.get(1)?.toDoubleOrNull()?.takeIf { it in 6.0..16.5 }
}
