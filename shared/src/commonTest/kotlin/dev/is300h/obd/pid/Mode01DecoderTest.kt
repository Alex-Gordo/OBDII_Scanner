package dev.is300h.obd.pid

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class Mode01DecoderTest {
    @Test
    fun rpm() {
        // 0x1AF8 / 4 = 1726 rpm
        val value = Mode01Decoder.decode(0x0C, byteArrayOf(0x41, 0x0C, 0x1A, 0xF8.toByte()))
        assertEquals(1726.0, value)
    }

    @Test
    fun coolantAndIat() {
        assertEquals(43.0, Mode01Decoder.decode(0x05, byteArrayOf(0x41, 0x05, 0x53)))
        assertEquals(10.0, Mode01Decoder.decode(0x0F, byteArrayOf(0x41, 0x0F, 0x32)))
    }

    @Test
    fun loadThrottleFuel() {
        assertEquals(100.0 * 128 / 255.0, Mode01Decoder.decode(0x04, byteArrayOf(0x41, 0x04, 0x80.toByte())))
        assertEquals(100.0 * 64 / 255.0, Mode01Decoder.decode(0x11, byteArrayOf(0x41, 0x11, 0x40)))
        assertEquals(100.0 * 200 / 255.0, Mode01Decoder.decode(0x2F, byteArrayOf(0x41, 0x2F, 0xC8.toByte())))
    }

    @Test
    fun controlModuleVoltage() {
        // 0x36B0 / 1000 = 14.000 V
        val value = Mode01Decoder.decode(0x42, byteArrayOf(0x41, 0x42, 0x36, 0xB0.toByte()))
        assertEquals(14.0, value)
    }

    @Test
    fun rejectsWrongPid() {
        assertNull(Mode01Decoder.decode(0x0C, byteArrayOf(0x41, 0x0D, 0x00)))
    }

    @Test
    fun decodeFromRawHeaderFrame() {
        val value = Mode01Decoder.decodeFromRaw(0x0C, "7E804410C1AF8>")
        assertEquals(1726.0, value)
    }

    @Test
    fun everyPidIsClearedWhenItStopsAnswering() {
        val pids = Mode01Decoder.DASHBOARD_PIDS + Mode01Decoder.TRIP_PIDS + 0x5B
        val full = pids.fold(Mode01Decoder.LiveSample()) { s, pid -> Mode01Decoder.apply(s, pid, 10.0) }
        assertEquals(10.0, full.rpm)
        val silent = pids.fold(full) { s, pid -> Mode01Decoder.apply(s, pid, null) }
        assertEquals(Mode01Decoder.LiveSample(noResponse = pids.toSet()), silent)
        assertEquals(emptySet(), Mode01Decoder.apply(silent, 0x0C, 10.0).noResponse - (pids.toSet() - 0x0C))
    }
}
