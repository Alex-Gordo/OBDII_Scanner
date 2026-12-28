package dev.is300h.obd.selftest

import dev.is300h.obd.selftest.MonitorNames.MISFIRE_ALL
import dev.is300h.obd.selftest.MonitorNames.MISFIRE_CYLINDERS

/** Misfires of one cylinder, or of the whole engine. A null means that the car did not give that count. */
data class MisfireCount(val cylinder: Int?, val thisDrive: Int?, val average: Int?, val overLimit: Boolean = false) {
    val any: Boolean get() = (thisDrive ?: 0) > 0 || (average ?: 0) > 0
    val known: Boolean get() = thisDrive != null || average != null
    val label: String get() = cylinder?.let { "Cylinder $it" } ?: "All cylinders"

    companion object {
        // SAE test numbers. Any other test of these monitors is the maker's own, and may not be a count.
        private const val AVERAGE = 0x0B
        private const val THIS_DRIVE = 0x0C

        fun isMisfire(monitor: Int): Boolean = monitor == MISFIRE_ALL || monitor in MISFIRE_CYLINDERS

        fun isCount(result: MonitorResult): Boolean =
            isMisfire(result.monitor) && (result.test == AVERAGE || result.test == THIS_DRIVE)

        /** One entry for each misfire monitor that answered, the cylinders first. */
        fun from(results: List<MonitorResult>): List<MisfireCount> = results.filter(::isCount)
            .groupBy { it.monitor }
            .map { (monitor, counts) ->
                // A result without limits has not run, unless it counted something anyway.
                fun count(test: Int) = counts.firstOrNull { it.test == test }
                    ?.takeUnless { it.raw == 0 && it.state == MonitorState.NO_RESULT }?.raw
                MisfireCount(
                    cylinder = monitor.takeIf { it in MISFIRE_CYLINDERS }?.let(MonitorNames::cylinder),
                    thisDrive = count(THIS_DRIVE),
                    average = count(AVERAGE),
                    overLimit = counts.any { it.state == MonitorState.FAILED },
                )
            }
            .sortedBy { it.cylinder ?: Int.MAX_VALUE }
    }
}
