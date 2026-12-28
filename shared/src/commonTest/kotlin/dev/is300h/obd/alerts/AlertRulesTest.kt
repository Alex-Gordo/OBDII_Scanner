package dev.is300h.obd.alerts

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder.LiveSample
import dev.is300h.obd.pid.NamedTemp
import dev.is300h.obd.session.HybridPoller
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class AlertRulesTest {
    private fun now(live: LiveSample = LiveSample(), hybrid: HybridSnapshot = HybridSnapshot()) =
        AlertRules.current(0L, live, hybrid, AlertSettings())

    private fun battery(celsius: Double) = HybridSnapshot(temperaturesC = listOf(NamedTemp("TB1", 30.0), NamedTemp("TB2", celsius)))

    @Test
    fun aWarmHybridBatteryIsANoticeAndAHotOneIsUrgent() {
        assertTrue(now(hybrid = battery(44.9)).isEmpty())
        assertEquals(false, now(hybrid = battery(45.0)).single().urgent)
        assertEquals(true, now(hybrid = battery(50.0)).single().urgent)
    }

    @Test
    fun becomingUrgentDoesNotWaitForTheCooldown() {
        val engine = AlertEngine()
        fun fired(nowMs: Long, celsius: Double) = engine.evaluate(nowMs, LiveSample(), battery(celsius), emptyList()).map { it.urgent }
        assertEquals(listOf(false), fired(0, 46.0))
        assertEquals(listOf(true), fired(5_000, 51.0))
        assertEquals(emptyList<Boolean>(), fired(10_000, 51.0))
    }

    @Test
    fun aHotEngineComesBeforeAHotBattery() {
        val both = now(LiveSample(coolantC = 110), battery(52.0).copy(inverterMg2TempC = 112.0))
        assertEquals(listOf(AlertKind.COOLANT, AlertKind.INVERTER, AlertKind.HV_TEMP), both.map { it.kind })
        assertTrue(both.all { it.urgent && AlertGuide.glance(it.kind).isNotBlank() })
    }

    @Test
    fun lowTwelveVoltIsUrgentOnlyOnTheMove() {
        assertEquals(false, now(LiveSample(controlModuleVoltage = 11.8, speedKmh = 0)).single().urgent)
        assertEquals(false, now(LiveSample(controlModuleVoltage = 11.8)).single().urgent)
        assertEquals(true, now(LiveSample(controlModuleVoltage = 11.8, speedKmh = 60)).single().urgent)
    }

    @Test
    fun onlyDangerousCodesAreUrgent() {
        val codes = listOf("P0301", "P0420").map { DtcDecoder.Dtc(it, DtcDecoder.Kind.STORED, "test") }
        val events = AlertEngine().evaluate(0, LiveSample(), HybridSnapshot(), codes)
        assertEquals(mapOf("P0301" to true, "P0420" to false), events.associate { it.code.orEmpty() to it.urgent })
    }

    @Test
    fun missingReadingsAreNamedOnceTheCarWasAsked() {
        assertTrue(AlertRules.blindSpots(LiveSample(), HybridSnapshot()).isEmpty())
        val asked = HybridSnapshot(pidStatus = mapOf("2187" to "no response"))
        assertEquals(
            listOf("engine coolant temperature", "hybrid battery temperature", "inverter temperature"),
            AlertRules.blindSpots(LiveSample(noResponse = setOf(0x05)), asked),
        )
        assertEquals(listOf("inverter temperature"), AlertRules.blindSpots(LiveSample(), asked.copy(temperaturesC = battery(30.0).temperaturesC)))
    }

    @Test
    fun theInverterIsWatchedOnEveryScreen() = runBlocking {
        val session = Elm327Session(MockObdTransport(VehicleProfiles.IS_300H_2019), CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val snapshot = HybridPoller(session, VehicleProfiles.IS_300H_2019).poll(includePowertrain = false)
        assertNotNull(snapshot.inverterMg1TempC)
        assertNull(snapshot.mg1Rpm)
        session.close()
    }
}
