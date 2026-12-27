package dev.is300h.obd.health

/**
 * Guided HV battery health test, similar in spirit to Dr. Prius "full battery test".
 *
 * The driver is told to accelerate hard, then stop, while the app records block
 * voltages at rest and under load. The score is a simple local heuristic — not a
 * Toyota diagnosis. Hybrid PIDs remain community-sourced.
 */
enum class HealthPhase { IDLE, REST_BEFORE, LOAD, REST_AFTER, DONE }

data class HealthSample(
    val timestampMs: Long,
    val phase: HealthPhase,
    val blockVolts: List<Double>,
    val minV: Double?,
    val maxV: Double?,
    val deltaV: Double?,
    val packCurrentA: Double?,
    val socPercent: Double?,
    val maxTempC: Double?,
)

data class BatteryHealthReport(
    val id: String,
    val timestampMs: Long,
    val profileId: String,
    val restMinV: Double?,
    val restMaxV: Double?,
    val restDeltaV: Double?,
    val loadMinV: Double?,
    val loadMaxV: Double?,
    val loadDeltaV: Double?,
    val restAfterDeltaV: Double?,
    /** Null when the test did not record enough to judge the pack. */
    val score: Int?,
    val notes: List<String>,
    val restBlocks: List<Double> = emptyList(),
    val loadBlocks: List<Double> = emptyList(),
    /** Recorded on the demo adapter. Never saved with real reports. */
    val demo: Boolean = false,
)
