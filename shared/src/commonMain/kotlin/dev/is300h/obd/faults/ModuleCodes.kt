package dev.is300h.obd.faults

import dev.is300h.obd.alerts.DtcGuide

/** Control units with their own trouble codes. The addresses are community data, unverified on these cars. */
enum class CarModule(val title: String, val requestId: String, val replyId: String) {
    BRAKES("Brakes (ABS)", "7B0", "7B8"),
    AIRBAGS("Airbags", "780", "788"),
}

/** The codes of one control unit. Null codes mean that there was no usable answer, which is not "no faults". */
data class ModuleCodes(
    val module: CarModule,
    val codes: List<String>?,
    /** The bytes of an answer that the app cannot read. */
    val unclear: String? = null,
) {
    val summary: String get() = when {
        unclear != null -> "Unclear answer"
        codes == null -> "Did not answer"
        codes.isEmpty() -> "No codes"
        else -> codes.joinToString()
    }

    fun explained(): List<String> = codes.orEmpty().map { "$it: ${DtcGuide.explain(it).meaning}" } +
        listOfNotNull(unclear?.let { "The app cannot read this answer, so there may be codes: $it" })

    companion object {
        const val NOTE = "Read with an unofficial Toyota request, so check it with a workshop. " +
            "\"Did not answer\" only means that the app could not ask. Trust the warning lights in the car."
        const val MOVING = "Brakes and airbags are only asked while the car stands still."
    }
}
