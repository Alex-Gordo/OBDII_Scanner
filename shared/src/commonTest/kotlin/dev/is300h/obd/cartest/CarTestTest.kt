package dev.is300h.obd.cartest

import dev.is300h.obd.elm.SafetyFilter
import dev.is300h.obd.session.connectTimed
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CarTestTest {
    @Test
    fun aParkedCarIsAskedEverythingAndThenItsAnswersAreRepeatedOnTheMove() = runTest {
        val (transport, session) = connectTimed(VehicleProfiles.ES_300H_2019)
        transport.park()
        val test = newTest()
        test.turnUntil(session, CarTestStep.RECORDING)
        val outcome = test.results.associate { (it.probe.unit.requestId + it.probe.request) to it.outcome }
        assertTrue(CarQuestions.HYBRID.all { it.unit.requestId + it.request in outcome })
        assertEquals(ProbeOutcome.ANSWERED, outcome["7E22181"], "a long reply")
        assertEquals(ProbeOutcome.ANSWERED, outcome["747221814"])
        assertEquals(ProbeOutcome.ANSWERED, outcome["700221F6D"])
        assertEquals(ProbeOutcome.ANSWERED, outcome["7DF0105"])
        assertEquals(ProbeOutcome.SILENT, outcome["7E22141"])
        assertEquals(2, transport.asked().count { it == "2141" }, "no answer gets a second chance")

        transport.park(false)
        repeat(40) { test.turn(session) }
        assertEquals(CarTestStep.RECORDING, test.step)
        val answered = test.results.filter { it.outcome == ProbeOutcome.ANSWERED }.map { it.probe.request }.toSet()
        val driving = transport.asked()
        assertTrue(driving.all { it in answered || it in setOf("010C", "010D") }, "nothing new on the move")
        assertTrue(driving.count { it == "2181" } >= 2 && driving.count { it == "221814" } >= 2 && "0105" in driving)
        assertTrue("0121" !in driving, "a counter that hardly moves is not worth the time")
        assertEquals("ATSH7DF", transport.sent.map { it.second }.last { it.startsWith("ATSH") })
    }

    @Test
    fun drivingOffEarlyLeavesTheRestForTheNextStop() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(6) { test.turn(session) }
        assertEquals(CarTestStep.ASKING, test.step)
        transport.park(false)
        test.turn(session)
        val (left, known) = test.left to test.results.map { it.probe.request }
        repeat(10) { test.turn(session) }
        assertEquals(CarTestStep.MOVING, test.step)
        assertEquals(left, test.left)
        assertTrue(transport.asked().all { it in known || it in setOf("010C", "010D") }, "${transport.asked()}")
        transport.park()
        test.turnUntil(session, CarTestStep.RECORDING)
    }

    @Test
    fun everyQuestionIsARead() = runTest {
        val all = CarQuestions.HYBRID + CarQuestions.standardOf((0..0xFF).toSet())
        assertEquals(all.size, all.map { it.unit to it.request }.toSet().size)
        assertTrue(all.all { SafetyFilter.checkExplorer(it.request).allowed && it.name.isNotBlank() })
    }

    @Test
    fun drivingOffInTheMiddleOfATurnStopsTheNewQuestions() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(2) { test.turn(session) }
        // From now on each command takes half a second, so the speed is old after a few of them.
        transport.extraMs = 500
        transport.sent.clear()
        val left = test.left
        test.turn(session)
        assertEquals(left, test.left, "pointing the adapter at the unit took longer than a speed of 0 counts")
        transport.extraMs = 250
        test.turn(session)
        assertTrue(test.left in left - 3..left - 1, "${test.left} of $left")
        transport.park(false)
        test.turn(session)
        assertEquals(CarTestStep.MOVING, test.step)
        transport.park()
        test.turn(session)
        assertEquals(CarTestStep.CATCHING_UP, test.step)
    }
}
