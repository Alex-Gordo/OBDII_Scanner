package dev.is300h.obd.sensors

import dev.is300h.obd.elm.SafetyFilter
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The replies are recordings from a 2019 ES 300h, published by OBDb (CC BY-SA 4.0). */
class EngineReadTest {
    private val reads = VehicleProfiles.ES_300H_2019.engineReads

    private fun decode(request: String, vararg frames: String): List<String>? {
        val read = reads.single { it.request == request }
        return read.decode(frames.joinToString("\r") + "\r>")?.mapIndexed { i, value -> read.values[i].text(value) }
    }

    @Test
    fun recordedRepliesGiveTheRecordedValues() {
        assertEquals(listOf("3 kPa"), decode("221074", "708056210740028"))
        assertEquals(listOf("675 r/min", "875 r/min"), decode("221043", "708056210431B23"))
        assertEquals(listOf("0 %"), decode("222829", "7080462282900"))
        assertEquals("16.3", decode("22105C", "7080762105C820B7FA0")?.single())
        assertEquals(List(4) { "0" }, decode("2210A7", "708076210A700000000"))
        assertEquals(listOf("65535 km"), decode("22106C", "7080562106CFFFF"))
        assertEquals(listOf(35.5), reads.single { it.request == "221046" }.decode("7080462104647\r>"))
        assertEquals(
            listOf("8000 kPa", "6940 kPa", "570 kPa"),
            decode("221F6D", "708100E621F6D1B0320", "7082102B60000000039", "7082200000000000000"),
        )
        assertEquals(
            listOf("2.2 %", "2.2 %", "-1.4 %", "-1.8 %", "-1.4 %"),
            decode("22102A", "708100862102A85857C", "708217B7C0000000000"),
        )
    }

    @Test
    fun refusedCutOrForeignRepliesGiveNothing() {
        assertNull(decode("221074", "708037F2231"))
        assertNull(decode("221074", "7080462107400"), "one byte is missing")
        assertNull(decode("221F6D", "708100E621F6D1B0320"), "the rest never came")
        assertNull(decode("221074", "7E8056210740028"), "another unit")
        assertNull(decode("221074", "708056210750028"), "another reading")
        assertNull(decode("221074", "NO DATA"))
    }

    @Test
    fun theSafetyFilterLetsEveryRequestPassUnchanged() {
        assertTrue(SafetyFilter.checkHeader(EngineRead.REQUEST_ID).allowed && SafetyFilter.checkHeader(EngineRead.REPLY_ID).allowed)
        for (read in reads) assertTrue(read.request.length == 6 && read.request.startsWith("22") && SafetyFilter.check(read.request).allowed)
        assertTrue(VehicleProfiles.IS_300H_2019.engineReads.isEmpty())
    }
}
