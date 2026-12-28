package dev.is300h.obd.pid

import kotlin.math.abs

/**
 * Hybrid power-flow model derived from live PIDs.
 *
 * Inspired by the one-screen Hybrid Assistant layout (engine, MG1, MG2, battery)
 * without copying that app's graphics or code. Missing PIDs leave arrows idle
 * and the UI shows "no response" for the missing numbers.
 */
enum class PowerFlowMode {
    UNKNOWN,
    IDLE,
    EV,
    ASSIST,
    CHARGE,
    REGEN,
}

data class PowerFlowState(
    val mode: PowerFlowMode,
    val engineToMg1: Boolean,
    val mg1ToBattery: Boolean,
    val batteryToMg2: Boolean,
    val mg2ToBattery: Boolean,
    val mg2ToWheels: Boolean,
    val wheelsToMg2: Boolean,
    val engineToWheels: Boolean,
    val batteryKw: Double?,
    val mg2Kw: Double?,
    val summary: String,
)

object PowerFlow {
    fun compute(live: Mode01Decoder.LiveSample, hybrid: HybridSnapshot): PowerFlowState {
        val rpm = live.rpm
        val speed = live.speedKmh ?: 0
        val current = hybrid.packCurrentA
        val mg2Torque = hybrid.mg2TorqueNm
        val mg2Rpm = hybrid.mg2Rpm
        val batteryKw = hybrid.packPowerKw ?: HybridSnapshot.packPowerKw(hybrid.packVoltageV, current)
        val mg2Kw = mechanicalKw(mg2Torque, mg2Rpm)

        val engineOn = rpm != null && rpm >= 400.0
        val moving = speed >= 3
        val discharging = current != null && current > 2.0
        val charging = current != null && current < -2.0
        val regenTorque = mg2Torque != null && mg2Torque < -5.0 && moving
        val driveTorque = mg2Torque != null && mg2Torque > 5.0

        val mode = when {
            // Moving with the engine off is EV. Nothing else can be told without the hybrid values.
            current == null && mg2Torque == null && (rpm == null || engineOn || !moving) -> PowerFlowMode.UNKNOWN
            moving && (regenTorque || (charging && !engineOn)) -> PowerFlowMode.REGEN
            !engineOn && moving && (discharging || driveTorque || current == null) -> PowerFlowMode.EV
            engineOn && charging -> PowerFlowMode.CHARGE
            engineOn && (discharging || driveTorque) -> PowerFlowMode.ASSIST
            engineOn && !moving -> PowerFlowMode.CHARGE
            else -> PowerFlowMode.IDLE
        }

        val engineToMg1 = engineOn && (mode == PowerFlowMode.CHARGE || mode == PowerFlowMode.ASSIST)
        val mg1ToBattery = engineToMg1 && (charging || mode == PowerFlowMode.CHARGE)
        val batteryToMg2 = mode == PowerFlowMode.EV || mode == PowerFlowMode.ASSIST
        val mg2ToBattery = mode == PowerFlowMode.REGEN
        val mg2ToWheels = moving && mode != PowerFlowMode.REGEN && mode != PowerFlowMode.IDLE && mode != PowerFlowMode.UNKNOWN
        val wheelsToMg2 = mode == PowerFlowMode.REGEN
        val engineToWheels = engineOn && moving && mode != PowerFlowMode.EV

        val summary = when (mode) {
            PowerFlowMode.UNKNOWN -> "Waiting for the hybrid battery current or motor torque."
            PowerFlowMode.IDLE -> "Idle / READY. Little pack current."
            PowerFlowMode.EV -> "EV drive: battery feeding MG2, engine off."
            PowerFlowMode.ASSIST -> "Hybrid assist: engine and battery sharing the load."
            PowerFlowMode.CHARGE -> "Engine / MG1 charging the HV battery."
            PowerFlowMode.REGEN -> "Regen: MG2 returning energy to the battery."
        }
        return PowerFlowState(
            mode = mode,
            engineToMg1 = engineToMg1,
            mg1ToBattery = mg1ToBattery,
            batteryToMg2 = batteryToMg2,
            mg2ToBattery = mg2ToBattery,
            mg2ToWheels = mg2ToWheels,
            wheelsToMg2 = wheelsToMg2,
            engineToWheels = engineToWheels,
            batteryKw = batteryKw,
            mg2Kw = mg2Kw,
            summary = summary,
        )
    }

    /** Mechanical kW ≈ torque_Nm * rpm / 9549. */
    fun mechanicalKw(torqueNm: Double?, rpm: Double?): Double? {
        if (torqueNm == null || rpm == null) return null
        if (abs(rpm) < 1.0) return 0.0
        return torqueNm * rpm / 9549.0
    }
}
