package dev.is300h.obd.faults

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FreezeFrameTest {
    @Test
    fun eachEcuKeepsItsOwnReadings() {
        var frames = FreezeFrameDecoder.causes("7E8054202000420\r7EA05420200 0A80\r\r>".replace(" ", ""))
        assertEquals(listOf("P0420" to "7E8", "P0A80" to "7EA"), frames.map { it.code to it.ecu })
        // Speed: 62 km/h on the engine ECU, 40 km/h on the hybrid ECU.
        frames = FreezeFrameDecoder.add(frames, 0x0D, "7E804420D003E\r7EA04420D0028\r\r>")
        // Coolant: only the engine ECU saved it.
        frames = FreezeFrameDecoder.add(frames, 0x05, "7E80442050083\r\r>")
        assertEquals(listOf(62, 40), frames.map { it.values.speedKmh })
        assertEquals(listOf(91, null), frames.map { it.values.coolantC })
        assertEquals(listOf("Speed" to "62 km/h", "Coolant" to "91 °C"), frames.first().readings())
    }

    @Test
    fun noCodeMeansNoFrame() {
        assertTrue(FreezeFrameDecoder.causes("7E805420200 0000\r\r>".replace(" ", "")).isEmpty())
        assertTrue(FreezeFrameDecoder.causes("").isEmpty())
        // "Service not supported" and a live reply are not frames.
        assertTrue(FreezeFrameDecoder.causes("7E8037F0212\r\r>").isEmpty())
        assertTrue(FreezeFrameDecoder.causes("7E804410D3E00\r\r>").isEmpty())
    }

    @Test
    fun aMissingReadingStaysUnknown() {
        val frame = FreezeFrame("P0420", "7E8")
        val same = FreezeFrameDecoder.add(listOf(frame), 0x0C, "").single()
        assertNull(same.values.rpm)
        assertTrue(same.readings().isEmpty())
    }
}
