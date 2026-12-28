package dev.is300h.obd.selftest

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class Mode06DecoderTest {
    private fun result(raw: Int, min: Int, max: Int, unit: Int = 0x0B) = MonitorResult(0x21, 0x80, unit, raw, min, max)

    @Test
    fun aListNamesItsMonitors() {
        assertEquals(setOf(0x01, 0x02, 0x20), Mode06Decoder.supported(0x00, "7E8064600C0000001\r\r>"))
        assertEquals(setOf(0xA2, 0xA5), Mode06Decoder.supported(0xA0, "7E80646A048000000\r\r>"))
        assertTrue(Mode06Decoder.supported(0x20, "7E8064600C0000001\r\r>").isEmpty(), "the answer to another question")
        assertTrue(Mode06Decoder.supported(0x00, "NO DATA\r\r>").isEmpty())
    }

    @Test
    fun twoResultsInOneLongReplyAreRead() {
        val raw = "7E8101346A20B240000\r7E8210000FFFFA20C24\r7E82200050000FFFF00\r\r>"
        val expected = listOf(
            MonitorResult(0xA2, 0x0B, 0x24, 0, 0, 0xFFFF),
            MonitorResult(0xA2, 0x0C, 0x24, 5, 0, 0xFFFF),
        )
        assertEquals(expected, Mode06Decoder.results(0xA2, raw))
        assertTrue(Mode06Decoder.results(0xA3, raw).isEmpty())
        assertTrue(Mode06Decoder.results(0xA2, raw.substringBefore("7E822")).isEmpty(), "a cut reply is not half a result")
    }

    @Test
    fun highUnitsAreSigned() {
        val leak = Mode06Decoder.results(0x3C, "7E8100A463CC9FDFFB0\r7E821FF000010000000\r\r>").single()
        assertEquals(listOf(-80, -256, 16), listOf(leak.raw, leak.min, leak.max))
        assertEquals("-0.080 kPa", leak.measured)
        assertEquals(MonitorState.PASSED, leak.state)
    }

    @Test
    fun theLimitsDecide() {
        assertEquals(MonitorState.PASSED, result(500, 0, 1000).state)
        assertEquals(MonitorState.CLOSE, result(950, 0, 1000).state)
        assertEquals(MonitorState.FAILED, result(1001, 0, 1000).state)
        assertEquals(MonitorState.FAILED, result(299, 300, 0xFFFF).state)
        assertEquals(MonitorState.CLOSE, result(310, 300, 0xFFFF).state)
        assertEquals(MonitorState.PASSED, result(310, 300, 1000).state, "between two limits nothing is close")
        assertEquals(MonitorState.NO_RESULT, result(0, 0, 0).state)
        assertEquals(MonitorState.NO_RESULT, result(7, 0, 0).state, "a car without limits has not failed")
        assertEquals(MonitorState.PASSED, result(400, 300, 0).state, "an empty upper limit")
    }

    @Test
    fun numbersComeWithTheirUnit() {
        assertEquals("0.500 V", result(500, 0, 1000).measured)
        assertEquals("at most 1.000 V", result(500, 0, 1000).allowed)
        assertEquals("at least 0.300 V", result(500, 300, 0xFFFF).allowed)
        assertEquals("0.300 V to 1.000 V", result(500, 300, 1000).allowed)
        assertEquals("12 (raw)", result(12, 0, 50, unit = 0x55).measured)
    }

    @Test
    fun everyMonitorHasAName() {
        val names = mapOf(
            0x01 to "Oxygen sensor, bank 1 sensor 1", 0x06 to "Oxygen sensor, bank 2 sensor 2", 0x22 to "Catalytic converter, bank 2",
            0x42 to "Oxygen sensor heater, bank 1 sensor 2", 0xA2 to "Misfires, cylinder 1", 0xE1 to "Test group E1",
        )
        for ((monitor, name) in names) assertEquals(name, MonitorNames.of(monitor))
    }

    @Test
    fun everyUnitHasItsStandardScale() {
        val thousand = mapOf(
            0x01 to "1000", 0x24 to "1000", 0x0A to "0.122 V", 0x0B to "1.000 V", 0x0C to "10.00 V", 0x0E to "1.000 A", 0x10 to "1.000 s",
            0x12 to "1000 s", 0x14 to "1000 Ω", 0x16 to "60.0 °C", 0x96 to "100.0 °C", 0x17 to "10.00 kPa", 0x1C to "10.00°",
            0x1E to "0.031", 0x20 to "3.906", 0xFD to "1.000 kPa", 0xFE to "0.250 kPa",
        )
        for ((unit, text) in thousand) assertEquals(text, MonitorUnits.format(unit, 1000), "unit ${unit.toString(16)}")
    }

    @Test
    fun aCarWithoutTheModeHasNoMonitors() {
        for (reply in listOf("7E8037F0611\r\r>", "NO DATA\r\r>", "?\r\r>")) assertTrue(Mode06Decoder.supported(0x00, reply).isEmpty(), reply)
    }
}
