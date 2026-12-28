package dev.is300h.obd.sensors

import dev.is300h.obd.pid.SupportList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StandardSensorsTest {
    private fun text(pid: Int, reply: String): String? {
        val sensor = StandardSensors.ALL.single { it.pid == pid }
        return sensor.decode(reply)?.let(sensor::text)
    }

    /** The example of the public PID list: BE1FA813. */
    @Test
    fun theCarsListNamesItsReadings() {
        val listed = SupportList.named(0x41, 0x00, "7E8064100BE1FA813\r\r>")
        val expected = setOf(1, 3, 4, 5, 6, 7, 0x0C, 0x0D, 0x0E, 0x0F, 0x10, 0x11, 0x13, 0x15, 0x1C, 0x1F, 0x20)
        assertEquals(expected, listed)
        assertEquals(listOf(3, 0x13, 0x1C), StandardSensors.undecoded(listed))
    }

    @Test
    fun severalControlUnitsAddUp() {
        val both = SupportList.named(0x41, 0x40, "7E806414040000000\r7EA06414004000000\r\r>")
        assertEquals(setOf(0x42, 0x46), both)
    }

    @Test
    fun publishedFormulas() {
        assertEquals("24 °C", text(0x46, "7E803414640\r\r>"))
        assertEquals("-12 °C", text(0x46, "7E80341461C\r\r>"))
        assertEquals("-21.9 %", text(0x07, "7E803410764\r\r>"))
        assertEquals("0.0 %", text(0x06, "7E803410680\r\r>"))
        assertEquals("1.000", text(0x44, "7E80441448000\r\r>"))
        assertEquals("600 °C", text(0x3C, "7E804413C1900\r\r>"))
        assertEquals("14.0 °", text(0x0E, "7E803410E9C\r\r>"))
        assertEquals("-1 Pa", text(0x32, "7E8044132FFFC\r\r>"))
        assertEquals("123457 km", text(0xA6, "7E80641A60012D687\r\r>"))
    }

    @Test
    fun aShortOrForeignReplyIsNoValue() {
        assertNull(text(0x44, "7E803414480\r\r>"))
        assertNull(text(0x46, "NO DATA\r\r>"))
        assertNull(text(0x46, "7E8037F0112\r\r>"))
        assertNull(text(0x46, "7E803410540\r\r>"))
    }

    @Test
    fun noReadingIsListedTwice() {
        assertEquals(StandardSensors.ALL.size, StandardSensors.ALL.map { it.pid }.toSet().size)
        assertEquals(StandardSensors.ALL.size, StandardSensors.ALL.map { it.name }.toSet().size)
        assertTrue(StandardSensors.undecoded((0..0xFF).toSet()).none { it % 0x20 == 0 })
    }
}
