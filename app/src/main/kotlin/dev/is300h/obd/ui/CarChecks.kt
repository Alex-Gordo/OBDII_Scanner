package dev.is300h.obd.ui

import dev.is300h.obd.faults.FaultReport

/** Answers of the diagnostic checks on the connected car. */
data class CarChecks(
    /** The car's own engine light. Null until the car has said so. */
    val lightOn: Boolean? = null,
    val faults: FaultReport? = null,
    val readingFaults: Boolean = false,
)
