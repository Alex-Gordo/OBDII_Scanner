package dev.is300h.obd.pid

import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.connection.words
import dev.is300h.obd.vehicle.BlockDecodeStyle
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A dead block or a broken sense wire must be shown, not taken for the end of the list. */
class DeadBlockTest {
    private val isStyle = VehicleProfiles.IS_300H_2019.blockStyle
    private val esStyle = VehicleProfiles.ES_300H_2019.blockStyle
    private val aux = ((12.6 + 40.0) * 65535.0 / 79.9).toInt()
    private val good = List(16) { 14.4 }

    private fun raw(volts: List<Double>) = volts.map { (it / ToyotaHybridDecoder.BLOCK_VOLTAGE_SCALE).toInt() }

    private fun decode(volts: List<Double>, style: BlockDecodeStyle, tail: List<Int> = listOf(aux, 2304)) =
        ToyotaHybridDecoder.decode2181(byteArrayOf(0x61, 0x81.toByte()) + words(raw(volts) + tail), style)

    private fun List<Double>.with(index: Int, volts: Double) = toMutableList().also { it[index] = volts }

    private fun alerts(snapshot: HybridSnapshot) =
        AlertRules.current(0, Mode01Decoder.LiveSample(), snapshot, AlertSettings()).map { it.kind }

    @Test
    fun aDeadBlockAnywhereKeepsTheListWholeAndWarns() {
        for (index in listOf(0, 4, 15)) for (volts in listOf(0.0, 1.0, 4.9)) {
            val snapshot = decode(good.with(index, volts), isStyle)
            assertEquals(16, snapshot.blockVolts.size, "block ${index + 1} at $volts V")
            assertEquals(12.6, snapshot.auxBatteryV!!, 0.05)
            assertEquals(230.4, snapshot.packVoltageV!!, 0.05)
            assertTrue(AlertKind.BLOCK_DELTA in alerts(snapshot))
        }
        assertTrue(alerts(decode(good, isStyle)).isEmpty())
    }

    @Test
    fun aBrokenSenseWireThatDoublesItsNeighbourIsShown() {
        val snapshot = decode(good.with(4, 0.0).with(5, 28.8), isStyle)
        assertEquals(16, snapshot.blockVolts.size)
        assertTrue(AlertKind.BLOCK_DELTA in alerts(snapshot))
    }

    @Test
    fun withoutTheAuxWordTheKnownNumberOfBlocksIsUsed() {
        assertEquals(16, decode(good.with(4, 0.0), isStyle, tail = emptyList()).blockVolts.size)
        assertEquals(16, decode(good, isStyle, tail = listOf(2304)).blockVolts.size)
    }

    @Test
    fun aMixedPackShowsItsDeadBlockButNotItsEmptySlots() {
        val pack = listOf(16.1, 16.0, 32.1, 32.0, 32.1, 32.0, 32.0, 32.1, 16.0, 16.1, 16.0)
        assertEquals(11, decode(pack + List(6) { 0.0 }, esStyle).blockVolts.size)
        val dead = decode(pack.with(3, 0.0), esStyle)
        assertEquals(11, dead.blockVolts.size)
        assertTrue(AlertKind.BLOCK_DELTA in alerts(dead))
    }

    @Test
    fun aControlUnitThatIsNotReadyHasNoBlocks() {
        val snapshot = decode(List(16) { 0.0 }, isStyle)
        assertTrue(snapshot.blockVolts.isEmpty())
        assertTrue(alerts(snapshot).isEmpty())
    }

    @Test
    fun aShortListSaysHowManyBlocksAreMissing() {
        assertEquals("ok (14 of 16)", decode(good.take(14), isStyle).pidStatus["2181"])
        assertEquals("ok (16)", decode(good, isStyle).pidStatus["2181"])
    }

    @Test
    fun aDeadLithiumCellIsShownAndPaddingIsNot() {
        fun cells(volts: List<Double>) = ToyotaMode22Decoder.decode22182E(
            byteArrayOf(0x62, 0x18, 0x2E) + words(volts.map { (it * 65535.0 / 5.0).toInt() }),
        ).blockVolts
        assertEquals(4, cells(listOf(3.7, 0.1, 3.7, 3.7, 0.0, 0.0)).size)
    }
}
