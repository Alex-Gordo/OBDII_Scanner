package dev.is300h.obd.selftest

enum class MonitorState(val title: String) {
    FAILED("Outside the limits"),
    CLOSE("Passed, close to the limit"),
    PASSED("Passed"),
    /** All zero limits: the test has not run since codes were cleared, or this car does not use it. */
    NO_RESULT("No result yet"),
}

/** One Mode 06 result: what the car measured the last time this self-test ran, and what it allows. */
data class MonitorResult(val monitor: Int, val test: Int, val unit: Int, val raw: Int, val min: Int, val max: Int) {
    val name: String get() = MonitorNames.of(monitor)

    // The lowest and highest numbers the format can hold mean "no limit on this side".
    private val hasMin get() = min != 0 && min != LOWEST_SIGNED
    private val hasMax get() = max != if (MonitorUnits.isSigned(unit)) HIGHEST_SIGNED else HIGHEST

    val state: MonitorState get() = when {
        min == 0 && max == 0 -> MonitorState.NO_RESULT
        // Some cars leave the upper limit empty when only the lower one counts.
        raw < min || (raw > max && max >= min) -> MonitorState.FAILED
        isClose -> MonitorState.CLOSE
        else -> MonitorState.PASSED
    }

    /** Only for a single positive limit. Between two limits there is no "getting worse" to see. */
    private val isClose: Boolean get() = when {
        hasMin == hasMax -> false
        hasMax -> max > 0 && raw >= max * (1 - CLOSE)
        else -> min > 0 && raw <= min * (1 + CLOSE)
    }

    val measured: String get() = MonitorUnits.format(unit, raw)

    val allowed: String get() = when {
        hasMin && hasMax && max >= min -> "${MonitorUnits.format(unit, min)} to ${MonitorUnits.format(unit, max)}"
        hasMin -> "at least ${MonitorUnits.format(unit, min)}"
        else -> "at most ${MonitorUnits.format(unit, max)}"
    }

    private companion object {
        const val CLOSE = 0.1
        const val HIGHEST = 0xFFFF
        const val HIGHEST_SIGNED = 0x7FFF
        const val LOWEST_SIGNED = -0x8000
    }
}
