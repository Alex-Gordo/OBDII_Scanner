package dev.is300h.obd.health

import dev.is300h.obd.elm.Fmt

/**
 * Shareable battery-test certificate text.
 *
 * Conceptually similar to a Dr. Prius shareable test certificate: dated score,
 * rest/load deltas, and a disclaimer. No proprietary layout or assets.
 */
object HealthCertificate {
    fun text(report: BatteryHealthReport, profileName: String): String = buildString {
        appendLine("Lexus Hybrid OBD — battery test certificate")
        appendLine("Profile: $profileName (${report.profileId})")
        appendLine("Report: ${report.id}")
        appendLine("Time (epoch ms): ${report.timestampMs}")
        appendLine("Score: ${report.score} / 100")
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
