package dev.is300h.obd.ui

import dev.is300h.obd.alerts.AlertEvent
import dev.is300h.obd.alerts.AlertKind
import dev.is300h.obd.health.BatteryHealthReport
import dev.is300h.obd.health.HealthBand
import dev.is300h.obd.health.HealthScore
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.vehicle.VehicleProfiles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Alerts and the battery score come with a reason, a meaning, and a next step. */
class ClusterExplanationsTest {
    private fun hot(at: Long) = AlertEvent(AlertKind.HV_TEMP, "HV battery temperature high", "Pack probe $at", at)

    private fun report(at: Long, profile: String, score: Int? = null): BatteryHealthReport {
        val (computed, notes) = HealthScore.compute(0.10, 0.28, 14.4, 14.1, 46.0)
        return BatteryHealthReport(
            "r$at", at, profile, 14.3, 14.4, 0.10, 14.0, 14.28, 0.28, 0.1, score ?: computed, notes,
        )
    }

    @Test
    fun repeatsBecomeOneLineWithTheNewestReading() {
        val alert = liveAlerts(ObdUiState(alerts = listOf(hot(3), hot(2), hot(1)))).single()
        assertEquals("Pack probe 3", alert.detail)
        assertTrue(alert.seen, alert.seen.endsWith("at least 3 times on this connection"))
        assertTrue(alert.meaning.isNotBlank() && alert.action.isNotBlank())
    }

    @Test
    fun differentCodesStaySeparate() {
        val codes = listOf("P0420", "P0A80").map { AlertEvent(AlertKind.NEW_DTC, "New DTC $it", "", 1L, it) }
        assertEquals(2, liveAlerts(ObdUiState(alerts = codes)).size)
    }

    @Test
    fun aLitLampAlwaysHasALine() {
        val state = ObdUiState(connectedName = "Veepeak", live = Mode01Decoder.LiveSample(coolantC = 107, controlModuleVoltage = 12.05))
        val reading = liveReading(state, "08:15")
        assertTrue(reading.warnCoolant && reading.warnBattery)
        assertEquals(listOf("Engine coolant hot", "12 V system low"), reading.alerts.map { it.title })
    }

    @Test
    fun aHotEngineIsOneLineNowAndStaysInTheListAfterwards() {
        val logged = AlertEvent(AlertKind.COOLANT, "Engine coolant hot", "Reading 106 °C.", 1L)
        val hot = ObdUiState(live = Mode01Decoder.LiveSample(coolantC = 108), alerts = listOf(logged))
        assertEquals("Happening now", liveAlerts(hot).single().seen)
        val cooled = liveAlerts(hot.copy(live = Mode01Decoder.LiveSample(coolantC = 92))).single()
        assertTrue(cooled.seen, cooled.seen.startsWith("Last seen"))
        assertEquals("HIGH", cooled.severity)
    }

    @Test
    fun aSavedTestExplainsItselfAfterARestart() {
        val own = ObdUiState().profile.id
        val health = liveHealth(ObdUiState(healthReports = listOf(report(1, own, 90), report(2, own), report(3, "another car"))))!!
        assertEquals(report(2, own).score, health.score)
        assertEquals(HealthBand.WATCH, health.band)
        assertTrue(health.losses.any { it.reason == "Blocks differ while accelerating" && it.points > 0 })
        assertTrue("points add up to the score", 100 - health.losses.sumOf { it.points } in health.score - 1..health.score + 1)
    }

    @Test
    fun aTestOfAnotherCarModelIsNotShown() {
        val other = VehicleProfiles.ALL.first { it.id != ObdUiState().profile.id }
        val state = ObdUiState(lastHealth = report(1, ObdUiState().profile.id))
        assertNotNull(liveHealth(state))
        assertNull(liveHealth(state.copy(profile = other)))
    }

    @Test
    fun noTestMeansNoScore() = assertNull(liveHealth(ObdUiState()))
}
