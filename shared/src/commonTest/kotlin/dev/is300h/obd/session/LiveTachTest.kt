package dev.is300h.obd.session

import dev.is300h.obd.connection.MockObdTransport
import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RPM = "010C"

/** The demo IS 300h with a slower link. Notes when each command was sent. */
private class TimedTransport(
    private val now: () -> Long,
    private val car: ObdTransport = MockObdTransport(VehicleProfiles.IS_300H_2019),
) : ObdTransport by car {
    val sent = mutableListOf<Pair<Long, String>>()

    override suspend fun write(data: ByteArray) {
        sent += now() to data.decodeToString().trim()
        delay(EXTRA_MS)
        car.write(data)
    }

    companion object {
        /** On top of the 25 ms of the demo adapter, 60 ms per command. */
        const val EXTRA_MS = 35L
    }
}

/** The same steps as one round of ObdRuntime's polling, without the screens. */
@OptIn(ExperimentalCoroutinesApi::class)
class LiveTachTest {
    private suspend fun TestScope.connect(): Pair<TimedTransport, Elm327Session> {
        val transport = TimedTransport({ currentTime })
        transport.connect()
        val session = Elm327Session(transport, backgroundScope)
        session.open()
        session.initialize()
        return transport to session
    }

    private suspend fun TestScope.rpmGaps(follow: Boolean): List<Long> {
        val (transport, session) = connect()
        val dash = DashboardPoller(session)
        repeat(4) {
            val live = DiagnosticPoller(session).pollTripPids(dash.poll(followRpm = follow))
            HybridPoller(session, VehicleProfiles.IS_300H_2019).poll()
            delay(125)
            if (follow) dash.pollRpm(live)
            delay(125)
        }
        return transport.sent.filter { it.second == RPM }.map { it.first }.zipWithNext { a, b -> b - a }
    }

    @Test
    fun followingReadsRpmSeveralTimesPerCycle() = runTest {
        val slow = rpmGaps(follow = false)
        val fast = rpmGaps(follow = true)
        assertTrue(fast.average() * 4 < slow.average(), "fast $fast, slow $slow")
        assertTrue(fast.max() < slow.max(), "fast $fast, slow $slow")
    }

    @Test
    fun everyRereadReachesTheScreen() = runTest {
        val (_, session) = connect()
        var published = 0
        DashboardPoller(session).poll(followRpm = true) { published++ }
        assertEquals(8, published)
    }

    @Test
    fun withTheEngineSoundRpmIsReadHalfAsOften() = runTest {
        val (transport, session) = connect()
        DashboardPoller(session).poll(drive = DriveSampler(session), followRpm = true)
        assertEquals(4, transport.sent.count { it.second == RPM })
    }

    @Test
    fun thePauseReadingAsksEveryEcuAfterATypedCommand() = runTest {
        val (transport, session) = connect()
        session.sendTyped("ATSH7E2")
        DashboardPoller(session).pollRpm(DashboardPoller(session).poll())
        val lastHeader = transport.sent.map { it.second }.last { it.startsWith("ATSH") }
        assertEquals("ATSH7DF", lastHeader)
    }
}
