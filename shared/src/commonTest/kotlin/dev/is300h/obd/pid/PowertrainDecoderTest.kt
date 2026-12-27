package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals

class PowertrainDecoderTest {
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
}
