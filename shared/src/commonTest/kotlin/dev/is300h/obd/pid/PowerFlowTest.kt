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
}
