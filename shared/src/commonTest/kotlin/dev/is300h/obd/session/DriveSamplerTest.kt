package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class DriveSamplerTest {
    @Test
    fun driveSamplerReadsSpeedAndPedalBetweenTheSlowerPids() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        var updates = 0
        val live = DashboardPoller(session, StandardReader(session, grouping = false)).poll(drive = DriveSampler(session)) { sample ->
            updates++
            assertTrue(sample.speedKmh != null && sample.acceleratorPedalPct != null)
        }
        assertEquals(Mode01Decoder.DASHBOARD_PIDS.size, updates)
        assertTrue(live.rpm != null && live.fuelLevelPct != null)
        session.close()
    }

    @Test
    fun driveSamplerStopsAskingForAPedalTheCarDoesNotReport() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        transport.silentPids = setOf(Mode01Decoder.PEDAL_PID)
        val sampler = DriveSampler(session)
        var live = Mode01Decoder.LiveSample()
        repeat(3) { live = sampler.poll(live) }
        assertNull(live.acceleratorPedalPct)
        assertTrue(live.speedKmh != null)
        assertTrue(Mode01Decoder.PEDAL_PID !in live.noResponse)
        transport.silentPids = emptySet()
        assertNull(sampler.poll(live).acceleratorPedalPct)
        session.close()
    }

    @Test
    fun aShortStallDoesNotTurnThePedalOffForTheRestOfTheConnection() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val sampler = DriveSampler(session)
        // Nothing answers, so this says nothing about the pedal.
        transport.silentPids = setOf(0x0D, Mode01Decoder.PEDAL_PID)
        var live = Mode01Decoder.LiveSample()
        repeat(4) { live = sampler.poll(live) }
        assertNull(live.acceleratorPedalPct)
        transport.silentPids = emptySet()
        assertTrue(sampler.poll(live).acceleratorPedalPct != null)
        session.close()
    }

    @Test
    fun onlyACompleteReplyCountsAsAnAnswer() {
        assertTrue(DriveSampler.isCompleteReply("NO DATA\r\r>"))
        assertTrue(DriveSampler.isCompleteReply("7E8 03 41 49 2A\r\r>"))
        assertFalse(DriveSampler.isCompleteReply("TIMEOUT"))
        assertFalse(DriveSampler.isCompleteReply("7E8 03 41"))
        assertFalse(DriveSampler.isCompleteReply("UNABLE TO CONNECT\r\r>"))
    }
}
