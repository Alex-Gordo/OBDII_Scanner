package dev.is300h.obd.session

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class CarSleepTest {
    @Test
    fun aCarThatIsOffIsAskedSeldomAndLaterEvenLess() = runTest {
        val (transport, session) = connectTimed()
        transport.car.unreachableCar = true
        val waiting = launch { CarSleep(session).waitUntilAwake() }
        fun asked() = transport.sent.count { !it.second.startsWith("AT") }.also { transport.sent.clear() }
        transport.sent.clear()
        advanceTimeBy(60_000)
        assertTrue(asked() in 8..10)
        advanceTimeBy(5 * 60_000)
        asked()
        advanceTimeBy(5 * 60_000)
        assertTrue(asked() in 8..10, "about twice a minute")
        assertFalse(waiting.isCompleted)
        transport.car.unreachableCar = false
        advanceTimeBy(35_000)
        assertTrue(waiting.isCompleted)
    }

    @Test
    fun aChangeOfVoltageAsksAtOnce() = runTest {
        val (transport, session) = connectTimed()
        transport.car.unreachableCar = true
        val waiting = launch { CarSleep(session).waitUntilAwake() }
        advanceTimeBy(10 * 60_000)
        transport.car.unreachableCar = false
        transport.car.restingVoltage = "14.2V"
        advanceTimeBy(2_500)
        assertTrue(waiting.isCompleted)
    }

    @Test
    fun onlyASlowLinkAsksForAFastOneAndNotTooOften() = runTest {
        val (transport, session) = connectTimed()
        val pace = LinkPace { currentTime }
        suspend fun asksIn(ms: Long): Int {
            val end = currentTime + ms
            var asks = 0
            while (currentTime < end) {
                if (pace.hasSlowedDown(session)) asks++
                kotlinx.coroutines.delay(1_000)
            }
            return asks
        }
        assertEquals(0, asksIn(60_000))
        transport.extraMs = 200
        assertTrue(asksIn(60_000) in 3..4)
        transport.extraMs = TimedTransport.EXTRA_MS
        assertEquals(0, asksIn(60_000))
    }

    @Test
    fun readingTheVoltageKeepsTheSetup() = runTest {
        val (transport, session) = connectTimed()
        session.restoreFunctional()
        AdapterVoltage.read(session)
        transport.sent.clear()
        session.restoreFunctional()
        assertTrue(transport.sent.isEmpty())
    }
}
