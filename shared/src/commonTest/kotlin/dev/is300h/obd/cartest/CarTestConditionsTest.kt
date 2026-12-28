package dev.is300h.obd.cartest

import dev.is300h.obd.session.connectTimed
import dev.is300h.obd.vehicle.VehicleProfiles
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/** Cars that sleep, hide their speed, or are no hybrids. */
class CarTestConditionsTest {
    @Test
    fun withoutASpeedNothingNewIsAsked() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        transport.car.silentPids = setOf(0x0D)
        val test = newTest()
        repeat(5) { test.turn(session) }
        assertEquals(CarTestStep.NO_SPEED, test.step)
        assertTrue(transport.asked().all { it.startsWith("01") } && test.results.isEmpty())
    }

    @Test
    fun aCarThatFallsAsleepIsNotTakenForASilentOne() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(3) { test.turn(session) }
        transport.car.unreachableCar = true
        val heard = test.heardAtMs
        repeat(3) { test.turn(session) }
        assertEquals(CarTestStep.NO_CAR, test.step)
        assertEquals(heard, test.heardAtMs)
        transport.car.unreachableCar = false
        test.turnUntil(session, CarTestStep.RECORDING)
        assertEquals(ProbeOutcome.ANSWERED, test.results.first { it.probe.request == "2181" }.outcome)
    }

    @Test
    fun aCarThatIsNotAHybridGetsOnlyStandardQuestions() = runTest {
        val (transport, session) = connectTimed(VehicleProfiles.GENERIC)
        transport.park()
        newTest(hybrid = false).turnUntil(session, CarTestStep.RECORDING)
        assertTrue(transport.asked().all { it.startsWith("01") })
    }

    @Test
    fun oneMissingSpeedDoesNotEndTheParkedPart() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(3) { test.turn(session) }
        transport.car.silentPids = setOf(0x0D)
        repeat(4) { test.turn(session) }
        assertEquals(CarTestStep.ASKING, test.step)
        test.turn(session)
        assertEquals(CarTestStep.NO_SPEED, test.step)
    }

    @Test
    fun silenceLongAfterTheLastQuestionsReopensNone() = runTest {
        val (transport, session) = connectTimed()
        transport.park()
        val test = newTest()
        repeat(9) { test.turn(session) }
        assertEquals(ProbeOutcome.SILENT, test.results.last().outcome)
        transport.park(false)
        test.turn(session)
        val left = test.left
        transport.car.unreachableCar = true
        test.turn(session)
        assertEquals(left, test.left)
    }
}
