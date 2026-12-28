package dev.is300h.obd.sensors

import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder.LiveSample
import dev.is300h.obd.pid.NamedTemp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SensorBoardTest {
    private val settings = AlertSettings()

    private fun board(
        live: LiveSample = LiveSample(),
        hybrid: HybridSnapshot = HybridSnapshot(),
        scan: SensorScan = SensorScan(),
        light: Boolean? = null,
        codes: List<DtcDecoder.Dtc>? = null,
        incomplete: Boolean = false,
        hasHybrid: Boolean = true,
    ) = SensorBoard(live, hybrid, scan, light, codes, incomplete, settings, hasHybrid)

    private fun SensorBoard.row(name: String) = sections.flatMap { it.rows }.single { it.name == name }

    @Test
    fun withoutReadingsNothingIsCalledOk() {
        val empty = board()
        assertTrue(empty.sections.flatMap { it.rows }.all { it.status == SensorStatus.NO_LIMIT && it.shown == "—" })
        val silent = board(LiveSample(noResponse = setOf(0x05)))
        assertEquals("No answer", silent.row("Coolant").shown)
    }

    @Test
    fun verdictsFollowTheAlerts() {
        for (coolant in listOf(20, 104, 105)) for (battery in listOf(30.0, 45.0, 50.0)) for (volts in listOf(11.9, 12.5, 14.0)) {
            val live = LiveSample(coolantC = coolant, controlModuleVoltage = volts, speedKmh = 50)
            val hybrid = HybridSnapshot(temperaturesC = listOf(NamedTemp("TB1", battery)), inverterMg1TempC = battery + 62)
            val alerts = AlertRules.current(0, live, hybrid, settings)
            val shown = board(live, hybrid)
            assertEquals(alerts.count { it.urgent }, shown.rows(SensorStatus.BAD).size, "$coolant $battery $volts")
            assertEquals(alerts.count { !it.urgent }, shown.rows(SensorStatus.WATCH).size, "$coolant $battery $volts")
        }
    }

    @Test
    fun aVoltageBetweenLowAndChargingGetsNoVerdict() {
        assertEquals(SensorStatus.NO_LIMIT, board(LiveSample(controlModuleVoltage = 12.5)).row("12 V system").status)
        assertEquals(SensorStatus.WATCH, board(LiveSample(controlModuleVoltage = 11.5)).row("12 V system").status)
        assertEquals(SensorStatus.OK, board(hybrid = HybridSnapshot(auxBatteryV = 14.1)).row("12 V system").status)
    }

    @Test
    fun codesAreOnlyNoneWhenTheCarAnswered() {
        assertNull(board().row("Fault codes").value)
        assertNull(board(light = false).row("Fault codes").value, "the light is also read by another check")
        val none = board(light = false, codes = emptyList()).row("Fault codes")
        assertEquals("None" to SensorStatus.OK, none.value to none.status)
        assertTrue("Brakes and airbags are not asked" in none.note.orEmpty())
        val partly = board(light = false, codes = emptyList(), incomplete = true).row("Fault codes")
        assertEquals("Not fully read" to SensorStatus.NO_LIMIT, partly.value to partly.status)
        val stored = board(light = true, codes = listOf(DtcDecoder.Dtc("P0420", DtcDecoder.Kind.STORED, "test")))
        assertEquals(SensorStatus.WATCH, stored.row("Fault codes").status)
        assertEquals(SensorStatus.WATCH, stored.row("Engine light").status)
    }

    @Test
    fun aCarWithoutHybridShowsNoHybridRows() {
        assertTrue(board(hasHybrid = false).sections.none { it.title == "Hybrid battery" || it.title == "Motors and inverter" })
    }

    @Test
    fun onlyTheLongFuelTrimIsJudged() {
        val scan = SensorScan(setOf(0x06, 0x07, 0x5C), asked = true, values = mapOf(0x06 to 15.0, 0x07 to -12.0, 0x5C to null))
        val shown = board(scan = scan)
        assertEquals(SensorStatus.NO_LIMIT, shown.row("Fuel trim, short term").status)
        assertEquals(SensorStatus.WATCH, shown.row("Fuel trim, long term").status)
        assertEquals("No answer", shown.row("Engine oil temperature").shown)
    }
}
