package dev.is300h.obd.selftest

/** What the car measured in its own self-tests. These numbers move before a trouble code appears. */
data class SelfTestReport(
    val timestampMs: Long,
    val carName: String,
    val results: List<MonitorResult>,
    /** False when the car did not say which tests it has. */
    val answered: Boolean = true,
    /** Monitors that the car lists, but gave no readable result for. */
    val unread: List<Int> = emptyList(),
    val demo: Boolean = false,
) {
    val misfires: List<MisfireCount> = MisfireCount.from(results)

    /** Everything except the misfire counts, worst first. */
    val tests: List<MonitorResult> = results.filterNot(MisfireCount::isCount).sortedBy { it.state }

    val unreadNames: List<String> get() = unread.map(MonitorNames::of)

    /** A listed misfire monitor without a count. "No misfires" cannot be said then. */
    private val countsMissing: Boolean get() = misfires.any { !it.known } || unread.any(MisfireCount::isMisfire)

    val headline: String get() {
        if (!answered) return "The car did not share its self-test results."
        val problems = problems()
        if (problems.isNotEmpty()) return (problems + listOfNotNull(MISSING.takeIf { countsMissing })).joinToString(" ")
        val finished = tests.any { it.state != MonitorState.NO_RESULT }
        val passed = when {
            !finished -> "The self-tests have no results yet."
            unread.any { !MisfireCount.isMisfire(it) } -> "Some self-tests could not be read. The other finished ones passed."
            else -> "Every finished self-test passed."
        }
        return when {
            misfires.none { it.known } -> if (finished) "$passed The car gave no misfire counts." else "The car has no self-test results yet."
            countsMissing -> "$passed $MISSING"
            else -> "$passed No misfires were counted."
        }
    }

    private fun problems(): List<String> {
        val failed = tests.filter { it.state == MonitorState.FAILED }.map { it.name }.distinct()
        val over = misfires.filter { it.overLimit }
        val counted = misfires.filter { it.any && !it.overLimit }
            // The total adds nothing once a cylinder is named.
            .filter { it.cylinder != null || misfires.none { other -> other.cylinder != null && other.any } }
        fun named(counts: List<MisfireCount>) = counts.joinToString { it.label.lowercase() }
        return listOfNotNull(
            failed.takeIf { it.isNotEmpty() }?.let { "Outside the car's own limits: ${it.joinToString("; ")}." },
            over.takeIf { it.isNotEmpty() }?.let { "More misfires than the car allows: ${named(it)}." },
            counted.takeIf { it.isNotEmpty() }?.let { "Misfires were counted: ${named(it)}." },
        )
    }

    private companion object {
        const val MISSING = "Some misfire counts are missing."
    }
}
