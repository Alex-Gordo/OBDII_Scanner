package dev.is300h.obd.ui

import dev.is300h.obd.faults.FaultReport

/** Answers of the diagnostic checks on the connected car. */
data class CarChecks(
    /** The car's own engine light, as last answered. Null until the car has said so. */
    val lightOn: Boolean? = null,
    val faults: FaultReport? = null,
    val readingFaults: Boolean = false,
) {
    /** A missed answer says nothing about the light, so the last one stands. */
    fun withLight(answer: Boolean?): CarChecks = copy(lightOn = answer ?: lightOn)
}
