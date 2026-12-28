package dev.is300h.obd.health

import dev.is300h.obd.pid.HybridSnapshot

class BatteryHealthSession {
    var phase: HealthPhase = HealthPhase.IDLE
        private set
    private val samples = mutableListOf<HealthSample>()

    val recorded: List<HealthSample> get() = samples.toList()

    fun start() {
        samples.clear()
        phase = HealthPhase.REST_BEFORE
    }

    /** Drop an unfinished test, so readings from two connections are never mixed. */
    fun cancel() {
        samples.clear()
        phase = HealthPhase.IDLE
    }

    fun advance() {
        phase = when (phase) {
            HealthPhase.IDLE -> HealthPhase.REST_BEFORE
            HealthPhase.REST_BEFORE -> HealthPhase.LOAD
            HealthPhase.LOAD -> HealthPhase.REST_AFTER
            HealthPhase.REST_AFTER -> HealthPhase.DONE
            HealthPhase.DONE -> HealthPhase.DONE
        }
    }

    fun instruction(): String = when (phase) {
        HealthPhase.IDLE -> "Park safely. Start the guided test when ready."
        HealthPhase.REST_BEFORE -> "Stay stopped in READY. Recording rest voltages."
        HealthPhase.LOAD -> "When safe, accelerate hard, then stop. Recording under load."
        HealthPhase.REST_AFTER -> "Stay stopped. Recording rest voltages after the load."
        HealthPhase.DONE -> "Test complete. Save the report."
    }

    fun record(nowMs: Long, hybrid: HybridSnapshot) {
        if (phase == HealthPhase.IDLE || phase == HealthPhase.DONE) return
        samples += HealthSample(
            timestampMs = nowMs,
            phase = phase,
            blockVolts = hybrid.blockVolts,
            minV = hybrid.minBlockV,
            maxV = hybrid.maxBlockV,
            deltaV = hybrid.deltaBlockV,
            packCurrentA = hybrid.packCurrentA,
            socPercent = hybrid.socPercent,
            maxTempC = hybrid.temperaturesC.maxOfOrNull { it.celsius },
        )
    }

    fun buildReport(id: String, nowMs: Long, profileId: String, demo: Boolean = false): BatteryHealthReport {
        val rest = samples.filter { it.phase == HealthPhase.REST_BEFORE }
        val load = samples.filter { it.phase == HealthPhase.LOAD && (it.packCurrentA ?: 0.0) >= HealthScore.MIN_LOAD_A }
        val after = samples.filter { it.phase == HealthPhase.REST_AFTER }
        val restDelta = rest.mapNotNull { it.deltaV }.maxOrNull()
        val loadDelta = load.mapNotNull { it.deltaV }.maxOrNull()
        val afterDelta = after.mapNotNull { it.deltaV }.maxOrNull()
        val restMean = rest.flatMap { it.blockVolts }.averageOrNull()
        val loadMean = load.flatMap { it.blockVolts }.averageOrNull()
        val maxTemp = samples.mapNotNull { it.maxTempC }.maxOrNull()
        val (score, notes) = HealthScore.compute(restDelta, loadDelta, restMean, loadMean, maxTemp)
        return BatteryHealthReport(
            id = id,
            timestampMs = nowMs,
            profileId = profileId,
            restMinV = rest.mapNotNull { it.minV }.minOrNull(),
            restMaxV = rest.mapNotNull { it.maxV }.maxOrNull(),
            restDeltaV = restDelta,
            loadMinV = load.mapNotNull { it.minV }.minOrNull(),
            loadMaxV = load.mapNotNull { it.maxV }.maxOrNull(),
            loadDeltaV = loadDelta,
            restAfterDeltaV = afterDelta,
            score = score,
            notes = notes,
            restBlocks = rest.lastOrNull()?.blockVolts.orEmpty(),
            loadBlocks = load.maxByOrNull { it.deltaV ?: 0.0 }?.blockVolts.orEmpty(),
            demo = demo,
        )
    }

    private fun List<Double>.averageOrNull(): Double? =
        if (isEmpty()) null else average()
}
