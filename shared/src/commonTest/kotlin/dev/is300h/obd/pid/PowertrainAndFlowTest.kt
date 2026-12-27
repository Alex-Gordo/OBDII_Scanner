package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PowertrainAndFlowTest {
    @Test
    fun mode21MgRpmAndTemp() {
        // 1500 rpm → 1500+32768 = 34268 = 0x85DC; temp 48 C → 88
        val payload = byteArrayOf(0x61, 0x61, 88, 86, 90, 0x85.toByte(), 0xDC.toByte())
        val mg = ToyotaPowertrainDecoder.decodeMode21Mg(payload, 0x61)!!
        assertEquals(48.0, mg.tempC)
        assertEquals(1500.0, mg.rpm)
    }

    @Test
    fun mode21Torque() {
        // 40 Nm → (40+4096)*8 = 33088 = 0x8140
        val payload = byteArrayOf(0x61, 0x68, 0x81.toByte(), 0x40)
        assertEquals(40.0, ToyotaPowertrainDecoder.decodeMode21Torque(payload, 0x68)!!, 0.01)
    }

    @Test
    fun mode22MgLayout() {
        val rpmRaw = 2100 + 32768
        val tqRaw = ((48.0 + 4096.0) * 8.0).toInt()
        val payload = byteArrayOf(
            0x62, 0x10, 0xA1.toByte(),
            (rpmRaw shr 8).toByte(), (rpmRaw and 0xFF).toByte(),
            0, 0, 0, 0,
            (tqRaw shr 8).toByte(), (tqRaw and 0xFF).toByte(),
        )
        val (rpm, torque) = ToyotaPowertrainDecoder.decodeMode22Mg(payload, 0x10, 0xA1)
        assertEquals(2100.0, rpm)
        assertEquals(48.0, torque!!, 0.05)
    }

    @Test
    fun sae019AVoltageAndCurrent() {
        val vRaw = (230.4 * 64).toInt()
        val iRaw = (-16.0 * 10).toInt() + 65536
        val payload = byteArrayOf(
            0x41, 0x9A.toByte(), 0xE0.toByte(), 0x00,
            (vRaw shr 8).toByte(), (vRaw and 0xFF).toByte(),
            (iRaw shr 8).toByte(), (iRaw and 0xFF).toByte(),
        )
        val (v, a) = ToyotaPowertrainDecoder.decode019A(payload)
        assertEquals(230.4, v!!, 0.05)
        assertEquals(-16.0, a!!, 0.05)
    }

    @Test
    fun mixedEsBlocksUsePairDelta() {
        val blocks = listOf(16.10, 16.04, 32.12, 32.06, 32.18, 16.06)
        val diff = VoltageDiff.evaluate(blocks)
        assertTrue(diff.mixedWidths)
        assertTrue(diff.rawDeltaV!! > 10.0)
        assertTrue(diff.pairDeltaV!! < 0.30)
        assertEquals(VoltageDiff.Band.HEALTHY, diff.band)
    }

    @Test
    fun pairBlockWatchBand() {
        val diff = VoltageDiff.evaluate(listOf(14.40, 14.52, 14.38, 14.41))
        assertFalse(diff.mixedWidths)
        assertEquals(0.14, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HEALTHY, diff.band)
        assertEquals(VoltageDiff.Band.WATCH, VoltageDiff.bandFor(0.25))
        assertEquals(VoltageDiff.Band.HIGH, VoltageDiff.bandFor(0.40))
    }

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
    fun aHalfDeadBlockInAnIsPackIsNotTakenForANarrowBlock() {
        val diff = VoltageDiff.evaluate(listOf(7.2) + List(15) { 14.4 })
        assertFalse(diff.mixedWidths)
        assertEquals(7.2, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HIGH, diff.band)
    }

    @Test
    fun mixedPackKeepsDriftThatCrossesSixteenVolts() {
        val diff = VoltageDiff.evaluate(listOf(15.80, 15.85, 16.20, 16.25, 32.10, 32.12))
        assertTrue(diff.mixedWidths)
        assertEquals(0.45, diff.pairDeltaV!!, 0.001)
        assertEquals(VoltageDiff.Band.HIGH, diff.band)

        val weakBlock = VoltageDiff.evaluate(listOf(12.0, 16.1, 16.1, 32.1, 32.1))
        assertEquals(4.1, weakBlock.pairDeltaV!!, 0.001)
    }
}
