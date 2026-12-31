package dev.is300h.obd.session

import dev.is300h.obd.connection.ObdTransport
import dev.is300h.obd.connection.TransportKind
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Other owners' lists do not fit every car. What never answers must not cost time in every round. */
class SilentQueriesTest {
    private val profile = VehicleProfiles.ES_300H_2019

    /** A car whose battery unit at 747 does not exist, unless [answers] says otherwise. */
    private class Car : ObdTransport {
        override val id = "car"
        override val displayName = "car"
        override val kind = TransportKind.BLE
        override var isConnected = true
        override val incoming = MutableSharedFlow<ByteArray>(extraBufferCapacity = 16)
        val sent = mutableListOf<String>()
        var answers = setOf("015B")
        override suspend fun connect() = Unit
        override suspend fun disconnect() = Unit
        override suspend fun write(data: ByteArray) {
            val command = data.decodeToString().trim()
            sent += command
            val reply = if (command.startsWith("AT")) "OK" else if (command in answers) "7EA03415B80" else "NO DATA"
            incoming.emit("$reply\r>".encodeToByteArray())
        }
    }

    private val car = Car()

    private var nowMs = 0L

    private suspend fun TestScope.poller() =
        HybridPoller(Elm327Session(car, backgroundScope).also { it.open() }, profile, SilentQueries { nowMs })

    @Test
    fun aQueryThatNeverAnswersIsLeftOutAfterThreeRounds() = runTest {
        val poller = poller()
        repeat(3) { poller.poll() }
        assertTrue("ATSH747" in car.sent)
        val full = poller.poll()
        car.sent.clear()
        val next = poller.poll()
        assertEquals(listOf("015B"), car.sent.filter { !it.startsWith("AT") })
        assertFalse("ATSH747" in car.sent)
        assertEquals(full.pidStatus.toList(), next.pidStatus.toList(), "still listed, in the same order")
        assertEquals("no response", next.pidStatus["2181"])
        assertTrue(next.pidStatus.getValue("015B").startsWith("ok"))
    }

    @Test
    fun itIsTriedAgainNowAndThenAndComesBack() = runTest {
        val poller = poller()
        repeat(5) { poller.poll() }
        car.sent.clear()
        repeat(60) { nowMs += 2_000; poller.poll() }
        assertEquals(2, car.sent.count { it == "2181" })
    }

    @Test
    fun aSlowQueryThatWakesUpLateIsHeardWithinTheNextMinute() = runTest {
        val poller = poller()
        var last = poller.poll()
        // As the app does it: temperatures only in every fourth poll.
        suspend fun rounds(count: Int) = repeat(count) { round ->
            nowMs += 2_000
            last = poller.poll(slowFrom = last.takeUnless { round % 4 == 0 })
        }
        rounds(60)
        car.sent.clear()
        rounds(40)
        assertTrue(car.sent.count { it == "2170" } in 1..2, "${car.sent.count { it == "2170" }}")
        car.answers += "2170"
        car.sent.clear()
        rounds(36)
        assertTrue(car.sent.count { it == "2170" } >= 1)
    }

    @Test
    fun aSilentCarTeachesNothing() = runTest {
        car.answers = emptySet()
        val poller = poller()
        repeat(6) { poller.poll() }
        car.sent.clear()
        poller.poll()
        assertTrue("2181" in car.sent)
    }

    @Test
    fun whatOnceAnsweredIsAlwaysAsked() = runTest {
        val silent = SilentQueries { nowMs }
        val queries = profile.hybridQueries.take(2)
        fun result(first: String) = dev.is300h.obd.pid.HybridSnapshot(pidStatus = mapOf(queries[0].id to first, queries[1].id to "ok"))
        silent.learn(queries, result("ok"))
        repeat(9) { silent.learn(queries, result("no response")) }
        assertEquals(queries, silent.worthAsking(queries))
    }
}
