package dev.is300h.obd.health

import dev.is300h.obd.elm.Fmt

/**
 * Shareable battery-test certificate text.
 *
 * Conceptually similar to a Dr. Prius shareable test certificate: dated score,
 * rest/load deltas, and a disclaimer. No proprietary layout or assets.
 */
object HealthCertificate {
    /**
     * @param time when the test ran, on the phone's clock
     * @return null when the test has no score. Such a report must not look like a result.
     */
    fun text(report: BatteryHealthReport, profileName: String, time: String): String? {
        val score = report.score ?: return null
        return build(report, score, profileName, time)
    }

    private fun build(report: BatteryHealthReport, score: Int, profileName: String, time: String): String = buildString {
        appendLine("Lexus Hybrid OBD — battery test certificate")
        if (report.demo) appendLine("DEMO. From the demo car or a replayed drive, not from a car now.")
        appendLine("Profile: $profileName (${report.profileId})")
        appendLine("Report: ${report.id}")
        appendLine("Time: $time")
        appendLine("Score: $score / 100")
        appendLine("Rest min/max/delta: ${v(report.restMinV)} / ${v(report.restMaxV)} / ${v(report.restDeltaV)}")
        appendLine("Load min/max/delta: ${v(report.loadMinV)} / ${v(report.loadMaxV)} / ${v(report.loadDeltaV)}")
        appendLine("Rest-after delta: ${v(report.restAfterDeltaV)}")
        if (report.restBlocks.isNotEmpty()) {
            appendLine("Rest blocks: ${report.restBlocks.joinToString { Fmt.fixed(it, 3) }}")
        }
        if (report.loadBlocks.isNotEmpty()) {
            appendLine("Load blocks: ${report.loadBlocks.joinToString { Fmt.fixed(it, 3) }}")
        }
        report.notes.forEach { appendLine("• $it") }
        appendLine("Community PIDs, unverified on this car. Not a Toyota diagnosis. Codes were not cleared.")
        appendLine("Read-only session.")
    }

    private fun v(value: Double?): String = value?.let { "${Fmt.fixed(it, 3)} V" } ?: "—"
}
