package dev.is300h.obd.sensors

import dev.is300h.obd.alerts.AlertRules
import dev.is300h.obd.alerts.AlertSettings
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder.LiveSample
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HybridRowsTest {
    private fun board(hybrid: HybridSnapshot, settings: AlertSettings = AlertSettings()) =
        SensorBoard(LiveSample(), hybrid, SensorScan(), null, null, false, settings, hasHybrid = true)

    private fun SensorBoard.row(name: String) = sections.flatMap { it.rows }.single { it.name == name }

    @Test
    fun aGapThatSetsOffTheUsersAlertIsNeverOk() {
        for (threshold in listOf(0.05, 0.15, 0.3, 0.5)) for (gap in listOf(0.04, 0.05, 0.15, 0.18, 0.25, 0.3, 0.45, 0.5)) {
            val own = AlertSettings(blockDeltaV = threshold)
            for (hybrid in listOf(HybridSnapshot(deltaBlockV = gap), HybridSnapshot(rawDeltaBlockV = gap))) {
                val alert = AlertRules.current(0, LiveSample(), hybrid, own).isNotEmpty()
                val status = board(hybrid, own).row("Gap between blocks").status
                assertTrue(!alert || status == SensorStatus.WATCH || status == SensorStatus.BAD, "$gap V with $threshold V is $status")
            }
        }
        assertEquals(SensorStatus.OK, board(HybridSnapshot(deltaBlockV = 0.1)).row("Gap between blocks").status)
    }

    @Test
    fun aMotorValueHasNoAnswerOnlyAfterAFullRound() {
        assertEquals("—", board(HybridSnapshot(pidStatus = mapOf("2181" to "ok"))).row("MG1 speed").shown)
        assertEquals("No answer", board(HybridSnapshot(pidStatus = mapOf(FULL_ROUND_ID to "no response"))).row("MG1 speed").shown)
        for (car in VehicleProfiles.ALL.filter { it.hybridSupported }) {
            assertTrue(car.powertrainQueries.any { it.id == FULL_ROUND_ID }, car.id)
        }
    }
}
