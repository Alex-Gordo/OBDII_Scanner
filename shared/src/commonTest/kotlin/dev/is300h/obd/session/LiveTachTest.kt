package dev.is300h.obd.session

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val RPM = "010C"

/** The same steps as one round of ObdRuntime's polling, without the screens. For a car that is asked for one reading at a time. */
class LiveTachTest {
    private fun singles(session: Elm327Session) = DashboardPoller(session, StandardReader(session, grouping = false))

    private suspend fun TestScope.rpmGaps(follow: Boolean): List<Long> {
        val (transport, session) = connectTimed()
        val dash = singles(session)
        val hybrid = HybridPoller(session, VehicleProfiles.IS_300H_2019)
        var pack = hybrid.poll()
        repeat(4) {
            val live = DiagnosticPoller(session, StandardReader(session, grouping = false)).pollTripPids(dash.poll(followRpm = follow))
            pack = hybrid.poll(slowFrom = pack.takeIf { follow })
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
        val (_, session) = connectTimed()
        var published = 0
        singles(session).poll(followRpm = true) { published++ }
        assertEquals(8, published)
    }

    @Test
    fun withTheEngineSoundRpmIsReadHalfAsOften() = runTest {
        val (transport, session) = connectTimed()
        singles(session).poll(drive = DriveSampler(session), followRpm = true)
        assertEquals(4, transport.sent.count { it.second == RPM })
    }

    @Test
    fun thePauseReadingAsksEveryEcuAfterATypedCommand() = runTest {
        val (transport, session) = connectTimed()
        session.sendTyped("ATSH7E2")
        DashboardPoller(session).pollRpm(DashboardPoller(session).poll())
        val lastHeader = transport.sent.map { it.second }.last { it.startsWith("ATSH") }
        assertEquals("ATSH7DF", lastHeader)
    }

    @Test
    fun aDeadAdapterIsNotAskedForExtraReadings() = runTest {
        val (transport, session) = connectTimed()
        val dash = singles(session)
        transport.silent = true
        dash.pollRpm(dash.poll(followRpm = true))
        assertEquals(1, transport.sent.count { it.second == RPM })
    }
}
