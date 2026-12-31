package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.Mode01Decoder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

/** Several readings in one request, and what happens with a car or adapter that does not go along. */
class StandardReaderTest {
    private val pids = listOf(0x0C, 0x0D, 0x05, 0x0F, 0x04, 0x11)

    private suspend fun StandardReader.values(pids: List<Int>): Map<Int, Double?> = buildMap { read(pids) { pid, value -> put(pid, value) } }

    private suspend fun TestScope.bench(): Triple<TimedTransport, Elm327Session, StandardReader> {
        val (transport, session) = connectTimed()
        session.restoreFunctional()
        transport.sent.clear()
        return Triple(transport, session, StandardReader(session))
    }

    private fun TimedTransport.requests() = sent.map { it.second }.also { sent.clear() }

    @Test
    fun aGroupGivesTheSameValuesAsSingleRequests() = runTest {
        val (transport, session, reader) = bench()
        transport.car.car.standing = true
        val slow = listOf(0x05, 0x0F, 0x42, 0x2F, 0x31, 0x11)
        transport.car.car.tick = 0
        val grouped = reader.values(slow)
        assertEquals(listOf("01050F422F3111"), transport.requests())
        val alone = StandardReader(session, grouping = false).values(slow)
        for (pid in slow - 0x42 - 0x11) assertEquals(assertNotNull(alone[pid]), grouped[pid], "reading $pid")
        assertEquals(14.1, assertNotNull(grouped[0x42]), 0.1)
        assertTrue(reader.faster)
    }

    @Test
    fun aCarThatRefusesGroupsLosesNoReadingAndIsSoonAskedOneAtATime() = runTest {
        val (transport, _, reader) = bench()
        transport.car.car.singleRequestsOnly = true
        repeat(2) { assertTrue(reader.values(pids).values.all { it != null }) }
        assertFalse(reader.groups || reader.faster)
        transport.requests()
        assertTrue(reader.values(pids).values.all { it != null })
        assertEquals(pids.size, transport.requests().size)
    }

    @Test
    fun aReadingTheCarDoesNotHaveIsAskedForAloneOnlyOnce() = runTest {
        val (transport, _, reader) = bench()
        transport.car.silentPids = setOf(0x0F)
        assertNull(reader.values(pids).getValue(0x0F))
        assertEquals(listOf("010C0D050F0411", "010F"), transport.requests())
        assertNull(reader.values(pids).getValue(0x0F))
        assertEquals(1, transport.requests().size)
        transport.car.silentPids = emptySet()
        assertNotNull(reader.values(pids)[0x0F], "a reading that comes back is shown again")
    }

    @Test
    fun aSilentCarSaysNothingAboutGroups() = runTest {
        val (transport, _, reader) = bench()
        transport.car.unreachableCar = true
        repeat(5) { assertTrue(reader.values(pids).values.all { it == null }) }
        assertEquals(10, transport.requests().size, "the group and one single request each time")
        transport.car.unreachableCar = false
        assertTrue(reader.values(pids).values.all { it != null } && reader.faster)
    }

    @Test
    fun aDeadAdapterCostsOneTimeoutPerGroup() = runTest {
        val (transport, _, reader) = bench()
        transport.silent = true
        assertTrue(reader.values(pids).values.all { it == null })
        assertTrue(reader.stalled && reader.groups)
        assertEquals(1, transport.requests().size)
    }

    @Test
    fun aFullPollShowsEngineSpeedWithEveryRequest() = runTest {
        val (transport, session, reader) = bench()
        var shown = 0
        val live = DashboardPoller(session, reader).poll(drive = DriveSampler(session, reader), followRpm = true) {
            assertTrue(it.rpm != null && it.speedKmh != null && it.acceleratorPedalPct != null)
            shown++
        }
        assertEquals(2, shown)
        assertTrue(transport.requests().all { it.startsWith("010C0D49") })
        assertEquals(emptySet(), live.noResponse)
    }

    @Test
    fun onlyASilentCarCountsAsSilent() = runTest {
        val (transport, session, reader) = bench()
        val dash = DashboardPoller(session, reader)
        transport.car.silentPids = Mode01Decoder.DASHBOARD_PIDS.toSet() - 0x42
        dash.poll()
        assertFalse(dash.carSilent, "one reading still answers")
        transport.car.unreachableCar = true
        dash.poll()
        assertTrue(dash.carSilent)
        transport.silent = true
        dash.poll()
        assertFalse(dash.carSilent, "that is the adapter")
    }
}
