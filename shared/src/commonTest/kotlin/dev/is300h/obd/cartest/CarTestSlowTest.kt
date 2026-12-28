package dev.is300h.obd.cartest

import dev.is300h.obd.session.connectTimed
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Pointing the adapter at a control unit takes longer than a speed of 0 counts. */
class CarTestSlowTest {
    @Test
    fun aSlowAdapterStillGetsToTheDrive() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        transport.extraMs = 400
        val test = newTest()
        test.turnUntil(session, CarTestStep.TOO_SLOW)
        assertEquals(CarQuestions.HYBRID.size, test.left)
        assertTrue(test.results.isNotEmpty() && test.results.all { it.probe.unit == CarUnit.STANDARD })
        transport.sent.clear()
        repeat(4) { test.turn(session) }
        assertTrue(transport.asked().any { it !in SPEEDS }, "it records while it tries")
        transport.park(false)
        repeat(3) { test.turn(session) }
        assertEquals(CarTestStep.TOO_SLOW, test.step)
        val known = test.results.map { it.probe.request }.toSet() + SPEEDS
        assertTrue(transport.asked().all { it in known } && transport.asked().any { it !in SPEEDS }, "it records on the move")
    }

    @Test
    fun anAdapterThatGetsFasterIsAskedTheRest() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        transport.extraMs = 400
        val test = newTest()
        test.turnUntil(session, CarTestStep.TOO_SLOW)
        transport.extraMs = 35
        test.turnUntil(session, CarTestStep.RECORDING)
        assertTrue(CarQuestions.HYBRID.all { probe -> test.results.any { it.probe == probe } })
    }

    @Test
    fun anUnevenAdapterLosesNothing() = runTest {
        for (seed in 1..5) {
            val random = Random(seed)
            val (transport, session) = connectTimed()
            transport.park()
            val test = newTest()
            repeat(1_500) {
                transport.extraMs = random.nextLong(200, 450)
                if (test.step != CarTestStep.RECORDING) test.turn(session)
            }
            assertEquals(CarTestStep.RECORDING, test.step)
            assertTrue(CarQuestions.HYBRID.all { probe -> test.results.any { it.probe == probe } })
        }
    }

    private companion object {
        val SPEEDS = setOf("010C", "010D")
    }
}
