package dev.is300h.obd.faults

import dev.is300h.obd.alerts.DtcGuide

/** Control units with their own trouble codes. The addresses are community data, unverified on these cars. */
enum class CarModule(val title: String, val noun: String, val requestId: String, val replyId: String) {
    BRAKES("Brakes (ABS)", "brakes", "7B0", "7B8"),
    AIRBAGS("Airbags", "airbags", "780", "788"),
}

/** One line about a unit. Urgent lines stand out on the screen. */
data class ModuleNote(val text: String, val urgent: Boolean = false)

/** The codes of one control unit. Null codes mean that there was no usable answer, which is not "no faults". */
data class ModuleCodes(
    val module: CarModule,
    val codes: List<String>?,
    /** The bytes of an answer that the app cannot read. */
    val unclear: String? = null,
) {
    val answered: Boolean get() = codes != null || unclear != null

    val summary: String get() = when {
        unclear != null -> "Unclear answer"
        codes == null -> "Did not answer"
        codes.isEmpty() -> "No codes"
        else -> codes.joinToString()
    }

    /** What the headline must not leave out. Null when there is nothing to warn of. */
    val warning: String? get() = when {
        unclear != null -> "The ${module.noun} may have codes, but their answer was unclear."
        codes.isNullOrEmpty() -> null
        else -> "The ${module.noun} report ${codes.joinToString()}."
    }

    /** What each code means, then what to do. Next to an urgent code, calmer advice would only distract. */
    fun notes(): List<ModuleNote> {
        val found = codes.orEmpty()
        val urgent = found.filter(DtcGuide::isUrgent)
        val advice = urgent.ifEmpty { found }.map { DtcGuide.explain(it).action }.distinct()
        return found.map { ModuleNote("$it: ${DtcGuide.explain(it).meaning}", it in urgent) } +
            advice.map { ModuleNote(it, urgent.isNotEmpty()) } +
            listOfNotNull(unclear?.let { ModuleNote("The app cannot read this answer, so there may be codes: $it") })
    }

    companion object {
        const val NOTE = "Not yet confirmed to work on this car, so check it with a workshop. " +
            "\"Did not answer\" only means that the app could not ask. Trust the warning lights in the car."
        const val MOVING = "Brakes and airbags are only asked while the car stands still."
    }
}
