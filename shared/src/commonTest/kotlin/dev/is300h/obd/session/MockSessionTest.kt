package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.DtcDecoder
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val FOUR_CODES = listOf(0x0A80, 0x0420, 0x0301, 0x0171)

class MockSessionTest {
    @Test
    fun demoAdapterReturnsMode01AndHybridBlocks() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val live = DashboardPoller(session).poll()
        assertTrue(live.rpm != null && live.rpm > 0)
        val hybrid = HybridPoller(session, VehicleProfiles.IS_300H_2019).poll()
        assertEquals(16, hybrid.blockVolts.size)
        assertTrue(hybrid.mg1Rpm != null)
        assertTrue(hybrid.mg2Rpm != null)
        assertTrue(hybrid.mg2TorqueNm != null)
        assertTrue(hybrid.socPercent != null)
        session.close()
    }

    @Test
    fun esDemoReturnsMixedBlocksAndDoesNotCrashOnMissingPid() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.ES_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val hybrid = HybridPoller(session, VehicleProfiles.ES_300H_2019).poll()
        assertTrue(hybrid.blockVolts.isNotEmpty())
        assertTrue(hybrid.blockVolts.size >= 11)
        assertTrue(hybrid.mixedBlockWidths || hybrid.blockVolts.any { it > 28.0 })
        assertTrue(hybrid.deltaBlockV != null && hybrid.deltaBlockV < 1.0)
        session.close()
    }

    @Test
    fun codesSurviveAHybridQuery() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        HybridPoller(session, VehicleProfiles.IS_300H_2019).poll(includePowertrain = false)
        val read = DiagnosticPoller(session).readDtcs(VehicleProfiles.IS_300H_2019)
        assertEquals(listOf("P0A80", "P0420", "P0301", "P0171"), read.stored.map { it.code })
        assertTrue(read.incomplete.isEmpty())
        session.close()
    }

    @Test
    fun wrongFlowControlCutsTheReplyAndIsReported() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.selectEcu("7E2", "7EA")
        val read = DtcDecoder.decodeFromRaw(session.send("03"), DtcDecoder.Kind.STORED, "test")
        assertEquals(2, read.codes.size)
        assertFalse(read.complete)
        session.close()
    }

    @Test
    fun incompleteReadKeepsEarlierCodesOfThatKind() {
        val stored = DtcDecoder.Dtc("P0171", DtcDecoder.Kind.STORED, "test")
        val pending = DtcDecoder.Dtc("P0420", DtcDecoder.Kind.PENDING, "test")
        val cut = DtcBundle(emptyList(), emptyList(), emptyList(), emptyList(), setOf(DtcDecoder.Kind.STORED))
        assertEquals(listOf(stored), cut.knownCodes(listOf(stored, pending)))
    }

    @Test
    fun rawCanModeWouldClearCodesAndTheFilterStopsIt() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        session.send("ATCAF0")
        session.send("0104")
        assertEquals(FOUR_CODES, transport.storedCodes)

        // Without the filter the same two commands clear the codes.
        session.send("ATCAF0", allowUnsafe = true)
        session.send("0104")
        assertTrue(transport.storedCodes.isEmpty())
        session.close()
    }

    @Test
    fun aPidThatStopsAnsweringEndsAsNull() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val poller = DashboardPoller(session)
        val before = poller.poll()
        assertTrue(before.rpm != null && before.speedKmh != null)
        transport.silentPids = setOf(0x0C)
        val after = poller.poll(before)
        assertNull(after.rpm)
        assertTrue(0x0C in after.noResponse)
        assertTrue(after.speedKmh != null)
        session.close()
    }

    @Test
    fun busLockIsReleasedBetweenExplorerStyleRequests() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        val dashboard = async {
            // Starts while the explorer-style request holds the header, then runs after release.
            delay(30)
            DashboardPoller(session).poll()
        }
        session.withBus {
            session.selectEcu("7E2", "7EA")
            session.send("2181", timeoutMs = 4_000)
            session.restoreFunctional()
        }
        val live = dashboard.await()
        assertTrue(live.rpm != null && live.rpm > 0)
        session.close()
    }

    @Test
    fun aCarThatCannotBeReachedIsNotReportedAsNoCodes() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.GENERIC, storedCodes = FOUR_CODES)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        transport.unreachableCar = true
        val read = DiagnosticPoller(session).readDtcs(VehicleProfiles.GENERIC)
        assertEquals(
            setOf(DtcDecoder.Kind.STORED, DtcDecoder.Kind.PENDING, DtcDecoder.Kind.PERMANENT),
            read.incomplete,
        )
        session.close()
    }

    @Test
    fun driveSamplerReadsSpeedAndPedalBetweenTheSlowerPids() = runBlocking {
        val transport = MockObdTransport(VehicleProfiles.IS_300H_2019)
        val session = Elm327Session(transport, CoroutineScope(Dispatchers.Default))
        session.open()
        session.initialize()
        var updates = 0
        val live = DashboardPoller(session).poll(drive = DriveSampler(session)) { sample ->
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
