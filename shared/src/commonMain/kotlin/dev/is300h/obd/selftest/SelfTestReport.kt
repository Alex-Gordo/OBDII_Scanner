package dev.is300h.obd.selftest

/** Misfires of one cylinder. A null means that the car did not give that count. */
data class CylinderMisfires(val cylinder: Int, val thisDrive: Int?, val average: Int?) {
    val any: Boolean get() = (thisDrive ?: 0) > 0 || (average ?: 0) > 0
}

/** What the car measured in its own self-tests. These numbers move before a trouble code appears. */
data class SelfTestReport(
    val timestampMs: Long,
    val carName: String,
    val results: List<MonitorResult>,
    /** False when the car did not say which tests it has. */
    val answered: Boolean = true,
    /** Tests the car has, but gave no readable result for. */
    val unread: List<String> = emptyList(),
    val demo: Boolean = false,
) {
    val misfires: List<CylinderMisfires> = results.filter { it.monitor in MonitorNames.MISFIRE_CYLINDERS }
        .groupBy { MonitorNames.cylinder(it.monitor) }
        .map { (cylinder, counts) ->
            fun count(test: Int) = counts.firstOrNull { it.test == test }?.raw
            CylinderMisfires(cylinder, count(THIS_DRIVE), count(AVERAGE))
        }
        .filter { it.thisDrive != null || it.average != null }.sortedBy { it.cylinder }

    /** Everything except the misfire counts, worst first. */
    val tests: List<MonitorResult> = results
        .filterNot { it.monitor in MonitorNames.MISFIRE_CYLINDERS || it.monitor == MonitorNames.MISFIRE_ALL }
        .sortedBy { it.state }

    val headline: String get() {
        val failed = tests.filter { it.state == MonitorState.FAILED }.map { it.name }.distinct()
        val misfiring = misfires.filter { it.any }.map { "${it.cylinder}" }
        val finished = tests.any { it.state != MonitorState.NO_RESULT }
        return when {
            !answered -> "The car did not share its self-test results."
            failed.isNotEmpty() || misfiring.isNotEmpty() -> listOfNotNull(
                "Outside the car's own limits: ${failed.joinToString("; ")}.".takeIf { failed.isNotEmpty() },
                "Misfires were counted in cylinder ${misfiring.joinToString()}.".takeIf { misfiring.isNotEmpty() },
            ).joinToString(" ")
            !finished && misfires.isEmpty() -> "The car has no self-test results yet."
            misfires.isEmpty() -> "Every finished self-test passed. The car gave no misfire counts."
            !finished -> "No misfires were counted. The other self-tests have no results yet."
            else -> "Every finished self-test passed, and no misfires were counted."
        }
    }

    private companion object {
        // SAE test numbers for the misfire monitors.
        const val AVERAGE = 0x0B
        const val THIS_DRIVE = 0x0C
    }
}
