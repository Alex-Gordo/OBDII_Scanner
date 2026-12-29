package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PowerFlowTest {
    @Test
    fun powerFlowEvAssistChargeRegen() {
        val ev = PowerFlow.compute(
            Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 30),
            HybridSnapshot(packCurrentA = 18.0, packVoltageV = 230.0, mg2TorqueNm = 40.0, mg2Rpm = 2000.0),
        )
        assertEquals(PowerFlowMode.EV, ev.mode)
        assertTrue(ev.batteryToMg2)

        val assist = PowerFlow.compute(
            Mode01Decoder.LiveSample(rpm = 1400.0, speedKmh = 50),
            HybridSnapshot(packCurrentA = 20.0, packVoltageV = 228.0, mg2TorqueNm = 70.0),
        )
        assertEquals(PowerFlowMode.ASSIST, assist.mode)

        val charge = PowerFlow.compute(
            Mode01Decoder.LiveSample(rpm = 1300.0, speedKmh = 40),
            HybridSnapshot(packCurrentA = -16.0, packVoltageV = 232.0, mg2TorqueNm = 18.0),
        )
        assertEquals(PowerFlowMode.CHARGE, charge.mode)
        assertTrue(charge.mg1ToBattery)

        val regen = PowerFlow.compute(
            Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 35),
            HybridSnapshot(packCurrentA = -22.0, packVoltageV = 233.0, mg2TorqueNm = -30.0, mg2Rpm = 2200.0),
        )
        assertEquals(PowerFlowMode.REGEN, regen.mode)
        assertTrue(regen.wheelsToMg2)
    }

    @Test
    fun missingHybridValuesAreNotCalledIdleOrCharging() {
        val none = HybridSnapshot()
        val driving = PowerFlow.compute(Mode01Decoder.LiveSample(rpm = 1500.0, speedKmh = 48), none)
        assertEquals(PowerFlowMode.UNKNOWN, driving.mode)
        assertTrue(driving.engineToWheels && !driving.mg2ToWheels)
        assertEquals(PowerFlowMode.UNKNOWN, PowerFlow.compute(Mode01Decoder.LiveSample(rpm = 1200.0, speedKmh = 0), none).mode)
        assertEquals(PowerFlowMode.EV, PowerFlow.compute(Mode01Decoder.LiveSample(rpm = 0.0, speedKmh = 30), none).mode)
    }

    @Test
    fun theBatteryIsOnlyNamedWhenItWorks() {
        fun flow(rpm: Double, kmh: Int, amps: Double, torque: Double) =
            PowerFlow.compute(Mode01Decoder.LiveSample(rpm = rpm, speedKmh = kmh), HybridSnapshot(packCurrentA = amps, mg2TorqueNm = torque))
        val cruise = flow(1800.0, 100, 0.5, 0.0)
        assertEquals(PowerFlowMode.ENGINE, cruise.mode)
        assertTrue(cruise.engineToWheels && !cruise.batteryToMg2 && !cruise.mg2ToWheels)
        val split = flow(1900.0, 60, 0.0, 70.0)
        assertEquals(PowerFlowMode.ENGINE, split.mode)
        assertTrue(split.engineToMg1 && split.mg2ToWheels && !split.batteryToMg2 && !split.mg1ToBattery)
        assertEquals(PowerFlowMode.IDLE, flow(1200.0, 0, 5.0, 0.0).mode, "a standing car is not driven")
        assertTrue(!flow(1500.0, 70, -20.0, -40.0).engineToWheels, "the engine does not push while the wheels charge")
    }
}
