package dev.is300h.obd.alerts

/** Short meanings for common trouble codes. Any other code gets its standard name, or is explained by its system letter. */
object DtcGuide {
    /** The hybrids press the brakes with an electric pump. Without it the pedal gets very hard. */
    private val brakeForce = setOf("C1252", "C1253", "C1256")
    private val coolantPump = setOf("P148F", "P261B", "P261C", "P261D")

    /** Faults that can strand the car, damage it, or involve high voltage. */
    private val urgent = setOf(
        "P0300", "P0301", "P0302", "P0303", "P0304",
        "P0A0F", "P0A78", "P0A7F", "P0A80", "P0A82", "P0A93", "P0A94", "P0AA6", "P3000", "U0293",
    ) + brakeForce + coolantPump

    fun isUrgent(code: String): Boolean = code in urgent

    fun explain(code: String?): AlertAdvice {
        val meaning = DTC_MEANINGS[code] ?: CodeLibrary.find(code)?.let { "Standard name: ${it.title}." } ?: when (code?.firstOrNull()) {
            'P' -> "A fault in the engine, gearbox, or hybrid system. This app has no description for this code."
            'C' -> "A fault in the chassis, such as brakes or steering. This app has no description for this code."
            'B' -> "A fault in the body systems, such as airbags or comfort. This app has no description for this code."
            'U' -> "Two control units had trouble talking to each other. This app has no description for this code."
            else -> "The car stored a trouble code."
        }
        val action = when {
            code == "P0AA6" -> "Have a hybrid workshop check it soon. Do not touch orange cables or parts."
            code in brakeForce -> "Do not drive until a workshop has checked the brakes."
            code in coolantPump -> "Watch the coolant temperature and have it checked soon. If it gets hot, stop safely and turn the car off."
            code in urgent -> "Drive gently and have it checked soon. If a warning light flashes or power drops, stop safely."
            else -> "Note the code and have it read by a workshop. If a warning light flashes or the car drives oddly, stop safely."
        }
        return AlertAdvice(meaning, "$action This app never clears codes.")
    }
}
