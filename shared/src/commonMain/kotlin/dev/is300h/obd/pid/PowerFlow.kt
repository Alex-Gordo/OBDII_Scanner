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
    /** The engine alone drives the car, straight and through the two motors. */
    ENGINE,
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
            // Without the speed, a braking motor can be what charges the battery.
            live.speedKmh == null && mg2Torque != null && mg2Torque < -5.0 -> PowerFlowMode.UNKNOWN
            moving && (regenTorque || (charging && rpm != null && !engineOn)) -> PowerFlowMode.REGEN
            // A missing engine speed does not mean that the engine is off.
            moving && rpm == null -> if (driveTorque && discharging) PowerFlowMode.EV else PowerFlowMode.UNKNOWN
            !engineOn && moving && (discharging || driveTorque || mg2Torque == null && current == null) -> PowerFlowMode.EV
            engineOn && charging -> PowerFlowMode.CHARGE
            engineOn && moving && discharging -> PowerFlowMode.ASSIST
            engineOn && moving -> PowerFlowMode.ENGINE
            else -> PowerFlowMode.IDLE
        }

        val engineToMg1 = engineOn && (mode == PowerFlowMode.CHARGE || mode == PowerFlowMode.ASSIST || (mode == PowerFlowMode.ENGINE && driveTorque))
        val mg1ToBattery = engineToMg1 && (charging || mode == PowerFlowMode.CHARGE)
        val batteryToMg2 = mode == PowerFlowMode.EV || mode == PowerFlowMode.ASSIST
        val mg2ToBattery = mode == PowerFlowMode.REGEN
        val mg2ToWheels = moving && when (mode) {
            PowerFlowMode.EV, PowerFlowMode.ASSIST -> true
            PowerFlowMode.ENGINE, PowerFlowMode.CHARGE -> driveTorque
            else -> false
        }
        val wheelsToMg2 = mode == PowerFlowMode.REGEN
        val engineToWheels = engineOn && moving && mode != PowerFlowMode.REGEN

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
        )
    }

    /** Mechanical kW ≈ torque_Nm * rpm / 9549. */
    fun mechanicalKw(torqueNm: Double?, rpm: Double?): Double? {
        if (torqueNm == null || rpm == null) return null
        if (abs(rpm) < 1.0) return 0.0
        return torqueNm * rpm / 9549.0
    }
}
