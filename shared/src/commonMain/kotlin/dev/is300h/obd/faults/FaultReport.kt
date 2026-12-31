package dev.is300h.obd.faults

import dev.is300h.obd.alerts.CodeLibrary
import dev.is300h.obd.alerts.DtcGuide
import dev.is300h.obd.pid.ReadinessDecoder

/** The answer to "why is the light on?". A null means that the car did not answer that question. */
data class FaultReport(
    val timestampMs: Long,
    val carName: String,
    val lightOn: Boolean?,
    val faults: List<Fault>,
    /** At least one code list was cut short or not read, so codes may be missing. */
    val incomplete: Boolean = false,
    val frames: List<FreezeFrame> = emptyList(),
    val readiness: ReadinessDecoder.Status? = null,
    val kmWithLight: Int? = null,
    val kmSinceClear: Int? = null,
    val warmUpsSinceClear: Int? = null,
    /** Brakes and airbags. Empty when they were not asked. */
    val modules: List<ModuleCodes> = emptyList(),
    val notParked: Boolean = false,
    val demo: Boolean = false,
) {
    /** Speaks for the engine and its light first, then for every other unit that has or may have codes. */
    val headline: String get() = (listOf(engineHeadline()) + modules.mapNotNull { it.warning }).joinToString(" ")

    private fun engineHeadline(): String {
        val codes = faults.filter { it.status == FaultStatus.CONFIRMED }.ifEmpty { faults }.joinToString { it.code }
        return when {
            lightOn == null && faults.isEmpty() -> "The car did not say whether its engine light is on."
            lightOn == null -> "The car reports $codes, but did not say whether its engine light is on."
            lightOn && faults.isEmpty() -> "The engine light is on, but the engine gave no code. Check again in a minute."
            lightOn -> "The engine light is on. The car reports $codes."
            faults.isEmpty() && incomplete -> "The engine light is off, but not every code list could be read."
            faults.isEmpty() -> "The engine light is off, and the engine reported no codes."
            else -> "The engine light is off, but the car remembers $codes."
        }
    }

    /** Self-tests that are not finished yet. Null when the car did not answer. */
    val unfinishedTests: List<String>? get() = readiness?.monitors?.filter { it.supported && !it.complete }?.map { it.name }

    /** What happened since the codes were last cleared. A recent clear can hide a fault. */
    fun history(): List<Pair<String, String>> = listOfNotNull(
        kmWithLight?.takeIf { lightOn == true }?.let { "Driven with the light on" to "$it km" },
        kmSinceClear?.let { "Driven since codes were cleared" to "$it km" },
        warmUpsSinceClear?.let { "Engine warm-ups since then" to "$it" },
    )

    /** @param time when the check ran, on the phone's clock */
    fun toText(time: String): String = buildString {
        if (demo) appendLine("DEMO. From the demo car or a replayed drive, not from a car now.")
        appendLine("$carName, $time")
        appendLine(headline)
        if (incomplete) appendLine(INCOMPLETE)
        for (fault in faults) {
            appendLine()
            appendLine("${fault.code}: ${fault.status.title}. ${fault.status.meaning}")
            val advice = DtcGuide.explain(fault.code)
            appendLine(advice.meaning)
            appendLine(advice.action)
            CodeLibrary.find(fault.code)?.causes?.takeIf { it.isNotEmpty() }?.let { causes ->
                appendLine("Likely causes, for all makes: ${causes.joinToString("; ") { it.text }}")
            }
        }
        for (frame in frames) {
            appendLine()
            appendLine("When ${frame.code} was stored")
            frame.readings().forEach { (label, value) -> appendLine("$label: $value") }
        }
        appendLine()
        history().forEach { (label, value) -> appendLine("$label: $value") }
        unfinishedTests?.let { appendLine("Unfinished self-tests: ${it.joinToString().ifEmpty { "none" }}") }
        for (module in modules) {
            appendLine("${module.module.title}: ${module.summary}")
            module.notes().forEach { appendLine(it.text) }
        }
        if (modules.isNotEmpty()) appendLine(ModuleCodes.NOTE)
        if (notParked) appendLine(ModuleCodes.MOVING)
        appendLine("Read-only. Codes were not cleared.")
    }

    companion object {
        const val INCOMPLETE = "Some code lists could not be read, so codes may be missing. Check again."
    }
}
