package dev.is300h.obd.alerts

/** Short meanings for common trouble codes. Any other code is explained by its system letter. */
object DtcGuide {
    private val known = mapOf(
        "P0117" to "The signal of the coolant temperature sensor is too low. The temperature shown may be wrong.",
        "P0118" to "The signal of the coolant temperature sensor is too high. The temperature shown may be wrong.",
        "P0128" to "The engine warms up too slowly, often because of the thermostat.",
        "P0171" to "The engine runs lean: too much air or too little fuel.",
        "P0172" to "The engine runs rich: too much fuel or too little air.",
        "P0300" to "Several cylinders misfire.",
        "P0301" to "Cylinder 1 misfires.",
        "P0302" to "Cylinder 2 misfires.",
        "P0303" to "Cylinder 3 misfires.",
        "P0304" to "Cylinder 4 misfires.",
        "P0401" to "Too little exhaust gas is recirculated (EGR).",
        "P0420" to "The catalytic converter works below its limit.",
        "P0442" to "There is a small leak in the fuel vapour system.",
        "P0455" to "There is a large leak in the fuel vapour system, sometimes just a loose fuel cap.",
        "P0456" to "There is a very small leak in the fuel vapour system.",
        "P0562" to "The 12 V system voltage is too low.",
        "P0A7F" to "The hybrid battery is worn.",
        "P0A80" to "The car judges that the hybrid battery needs replacing.",
        "P0A82" to "The hybrid battery's cooling fan does not work as it should.",
        "P0A93" to "The inverter is not cooled well enough.",
        "P0AA6" to "The high voltage system may be leaking current to the body.",
        "P3000" to "The hybrid battery control reports a fault.",
    )

    /** Faults that can strand the car, damage it, or involve high voltage. */
    private val urgent = setOf("P0300", "P0301", "P0302", "P0303", "P0304", "P0A7F", "P0A80", "P0A82", "P0A93", "P0AA6", "P3000")

    fun isUrgent(code: String): Boolean = code in urgent

    fun explain(code: String?): AlertAdvice {
        val meaning = known[code] ?: when (code?.firstOrNull()) {
            'P' -> "A fault in the engine, gearbox, or hybrid system. This app has no description for this code."
            'C' -> "A fault in the chassis, such as brakes or steering. This app has no description for this code."
            'B' -> "A fault in the body systems, such as airbags or comfort. This app has no description for this code."
            'U' -> "Two control units had trouble talking to each other. This app has no description for this code."
            else -> "The car stored a trouble code."
        }
        val action = when {
            code == "P0AA6" -> "Have a hybrid workshop check it soon. Do not touch orange cables or parts."
            code in urgent -> "Drive gently and have it checked soon. If a warning light flashes or power drops, stop safely."
            else -> "Note the code and have it read by a workshop. If a warning light flashes or the car drives oddly, stop safely."
        }
        return AlertAdvice(meaning, "$action This app never clears codes.")
    }
}
