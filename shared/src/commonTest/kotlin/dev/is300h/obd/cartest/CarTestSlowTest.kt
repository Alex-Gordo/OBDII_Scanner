package dev.is300h.obd.cartest

import dev.is300h.obd.session.connectTimed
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
        assertEquals(CarQuestions.HYBRID.size, test.leftOut)
        assertTrue(test.results.isNotEmpty() && test.results.all { it.probe.unit == CarUnit.STANDARD })
        transport.park(false)
        repeat(3) { test.turn(session) }
        assertEquals(CarTestStep.TOO_SLOW, test.step)
        assertTrue(transport.asked().any { it !in setOf("010C", "010D") }, "it records on the move")
    }

    @Test
    fun aShortDelayLeavesNothingOut() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(2) { test.turn(session) }
        repeat(2) {
            transport.extraMs = 500
            repeat(2) { test.turn(session) }
            transport.extraMs = 35
            test.turn(session)
        }
        test.turnUntil(session, CarTestStep.RECORDING)
        assertEquals(0, test.leftOut)
    }
}
