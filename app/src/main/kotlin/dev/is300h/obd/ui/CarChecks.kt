package dev.is300h.obd.ui

import dev.is300h.obd.battery.RestingVoltage
import dev.is300h.obd.faults.FaultReport
import dev.is300h.obd.hybridtest.HybridTestReport
import dev.is300h.obd.selftest.SelfTestReport
import dev.is300h.obd.sensors.SensorScan

/** Answers of the diagnostic checks on the connected car. */
data class CarChecks(
    /** The car's own engine light, as last answered. Null until the car has said so. */
    val lightOn: Boolean? = null,
    /** The regular code read has run on this connection, so an empty list of codes means something. */
    val codesRead: Boolean = false,
    val faults: FaultReport? = null,
    val readingFaults: Boolean = false,
    val selfTests: SelfTestReport? = null,
    val readingSelfTests: Boolean = false,
    val hybridTest: HybridTestReport? = null,
    /** How far the hybrid sensor test is. Null when it does not run. */
    val hybridTestProgress: String? = null,
    val runningUsedCar: Boolean = false,
    /** The voltage at the plug when this connection opened. */
    val plugVoltage: RestingVoltage? = null,
    /** False when the app was connected to a car less than an hour earlier. */
    val rested: Boolean = true,
    /** Saved resting readings of all cars. */
    val resting: List<RestingVoltage> = emptyList(),
    /** Which standard readings the car offers, and the values of the extra ones. */
    val sensors: SensorScan = SensorScan(),
) {
    /** A missed answer says nothing about the light, so the last one stands. */
    fun withLight(answer: Boolean?): CarChecks = copy(lightOn = answer ?: lightOn)
}
