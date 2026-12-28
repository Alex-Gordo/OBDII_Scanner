package dev.is300h.obd.hybridtest

/** Why a test ended before its last question. */
enum class HybridTestStop(val text: String) {
    MOVING("The test stopped because the car was moving. Park and try again."),
    NO_SPEED("The test stopped because the car did not report its speed, so the app cannot tell that it stands still."),
    ADAPTER("The test stopped because the adapter did not finish an answer. Try again."),
}

/** Which hybrid readings a car answers. It says nothing about whether the values are right. */
data class HybridTestReport(
    val timestampMs: Long,
    val carName: String,
    val results: List<ProbeResult>,
    val total: Int,
    val stop: HybridTestStop? = null,
    val demo: Boolean = false,
) {
    val answered: Int get() = results.count { it.outcome == ProbeOutcome.ANSWERED }

    val headline: String get() = when {
        results.isEmpty() -> "No hybrid reading was asked."
        answered == 0 -> "None of the ${results.size} hybrid readings asked was answered."
        else -> "$answered of ${results.size} hybrid readings asked were answered."
    }

    /** By control unit, in the order they were asked. */
    val byUnit: Map<HybridUnit, List<ProbeResult>> get() = results.groupBy { it.probe.unit }

    /** For sharing. The bytes are what a later version needs to show the values. */
    fun toText(time: String): String = buildString {
        appendLine("Hybrid sensor test")
        if (demo) appendLine("DEMO, simulated car")
        appendLine("$carName, $time")
        appendLine(headline)
        stop?.let { appendLine(it.text) }
        if (results.size < total) appendLine("Not asked: ${total - results.size} of $total")
        for ((unit, answers) in byUnit) {
            appendLine()
            appendLine("${unit.title} (${unit.requestId})")
            answers.forEach { appendLine("${it.probe.request} ${it.probe.name}: ${it.outcome.title}${it.detail.ifNotEmpty(": ")}") }
        }
        appendLine()
        appendLine("Read-only. $CREDIT")
    }

    private fun String.ifNotEmpty(before: String) = if (isEmpty()) "" else before + this

    companion object {
        const val CREDIT = "Request list adapted from OBDb (github.com/OBDb/Lexus-ES-300h), CC BY-SA 4.0 " +
            "(creativecommons.org/licenses/by-sa/4.0)."
    }
}
