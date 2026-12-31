package dev.is300h.obd.cartest

import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class CarRecordingTest {
    private val header = CarTestText.header(VehicleProfiles.ES_300H_2019.displayName, "now", demo = false)

    private fun recording(vararg lines: String) = assertNotNull(CarRecording.parse(header + lines.joinToString("\n")))

    @Test
    fun aReplyIsTheNewestOneOfItsQuestionAtItsAddress() {
        val drive = recording(
            "1.00,7DF,010D,7E803410D00", "2.00,7E2,2181,7EA10AA|7EA21BB", "5.00,7DF,010D,7E803410D20",
        )
        assertEquals(VehicleProfiles.ES_300H_2019, drive.profile)
        assertEquals("7E803410D00", drive.reply(4_999, "7DF", "010D"))
        assertEquals("7E803410D20", drive.reply(5_000, "7DF", "010D"))
        assertEquals("7EA10AA\r7EA21BB", drive.reply(6_000, "7E2", "2181"))
        assertNull(drive.reply(1_500, "7E2", "2181"), "not asked yet")
        assertNull(drive.reply(6_000, "7DF", "2181"), "asked at another address")
    }

    @Test
    fun theReplayStartsShortlyBeforeTheCarMoves() {
        assertEquals(290_000, recording("1.00,7DF,010D,7E803410D00", "300.00,7DF,010D,7E803410D05").startMs)
        assertEquals(1_000, recording("1.00,7DF,010D,7E803410D00", "4.00,7DF,010D,7E803410D05").startMs)
        assertEquals(1_000, recording("1.00,7DF,010D,7E803410D00", "300.00,7DF,010D,7E803410D00").startMs, "never moved")
    }

    @Test
    fun anOldReplyIsNotShownWhileTheCarOrTheAdapterWasSilent() {
        val drive = recording(
            "1.00,7DF,0105,7E803410550", "2.00,7DF,010D,7E803410D20", "3.00,7DF,010C,NO DATA", "3.10,7DF,010D,NO DATA",
            "9.00,7DF,010D,7E803410D20", "# 10.00 adapter lost", "100.00,7DF,010D,7E803410D21",
        )
        assertNotNull(drive.reply(2_500, "7DF", "0105"))
        assertNull(drive.reply(4_000, "7DF", "0105"), "the car was off")
        assertNotNull(drive.reply(9_500, "7DF", "0105"))
        assertNull(drive.reply(60_000, "7DF", "010D"), "the adapter was away")
        assertEquals("7E803410D21", drive.reply(100_000, "7DF", "010D"))
    }

    /** Speed every [turnMs] from 3 to 603 seconds. */
    private fun drive(turnMs: Int) = (3_000..603_000 step turnMs).map { "${it / 1000.0},7DF,010D,7E803410D50" }.toTypedArray()

    @Test
    fun aValueFromTheParkedMinutesDoesNotStayForTheWholeDrive() {
        val parked = arrayOf("1.00,7DF,010E,7E803410E8A", "1.10,7DF,012F,7E803412F80", "1.20,7DF,0100,7E8064100FFFFFFFF", "1.30,7E2,2181,NO DATA")
        val drive = recording(*parked, *drive(turnMs = 1_500))
        assertNotNull(drive.reply(60_000, "7DF", "010E"))
        assertNull(drive.reply(62_000, "7DF", "010E"), "the timing of the parked car")
        assertNotNull(drive.reply(600_000, "7DF", "012F"), "the fuel level hardly changes")
        assertNotNull(drive.reply(600_000, "7DF", "0100"))
        val slow = recording(*parked, *drive(turnMs = 5_000))
        assertNotNull(slow.reply(140_000, "7DF", "010E"), "a slow adapter comes around later")
        assertNull(slow.reply(160_000, "7DF", "010E"))
    }

    @Test
    fun cutLinesAreLeftOutAndOtherFilesAreRefused() {
        val drive = recording("1.00,7DF,010D,7E803410D20", "2.00,7DF,010D,7E8|UNFINISHED", "x,7DF,010D,1", "3.00,7DF,01")
        assertEquals(1_000, drive.endMs)
        assertEquals("7E803410D20", drive.reply(3_000, "7DF", "010D"))
        assertNull(CarRecording.parse(header))
        assertNull(CarRecording.parse(""))
        assertNull(CarRecording.parse("time,speed\n1.00,7DF,010D,7E803410D20"))
    }
}
