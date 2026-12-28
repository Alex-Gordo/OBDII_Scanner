package dev.is300h.obd.cartest

import dev.is300h.obd.session.connectTimed
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

class CarTestTroubleTest {
    private val charge = CarQuestions.HYBRID.first()
    private val fan = CarQuestions.HYBRID[1]

    @Test
    fun aQuestionThatBlocksTheAdapterIsAskedOnceMoreAtTheEnd() {
        val queue = QuestionQueue().apply { add(listOf(charge, fan)) }
        queue.done(charge, null)
        assertEquals(listOf(fan, charge), queue.nextBatch())
        queue.done(fan, ProbeResult(fan, ProbeOutcome.REFUSED))
        queue.done(charge, null)
        assertEquals(0, queue.left)
        assertEquals(ProbeOutcome.UNCLEAR, queue.results.last().outcome)
    }

    @Test
    fun anAnswerThatKeepsBlockingTheAdapterIsLeftOut() {
        val queue = QuestionQueue().apply { add(listOf(charge)) }
        queue.done(charge, ProbeResult(charge, ProbeOutcome.ANSWERED, "92"))
        repeat(2) { queue.stalled(charge) }
        assertEquals(listOf(charge), queue.repeatable())
        queue.stalled(charge)
        assertTrue(queue.repeatable().isEmpty())
    }

    @Test
    fun onlySilenceRightBeforeTheCarFellAsleepIsDoubted() {
        val queue = QuestionQueue().apply { add(listOf(charge)) }
        queue.nextBatch()
        assertEquals(listOf(false, true), List(2) { queue.done(charge, ProbeResult(charge, ProbeOutcome.SILENT)) })
        queue.trustLastBatch()
        queue.doubtLastBatch()
        assertEquals(0, queue.left)
    }

    @Test
    fun aStuckAdapterCostsOneQuestionForEachTurn() = runTest {
        val (transport, session) = connectTimed()
        transport.car.car.standing = true
        val test = CarTest(hybrid = true, demo = false, { 0 }) { _, _ -> }
        repeat(3) { test.turn(session) }
        transport.silent = true
        transport.sent.clear()
        test.turn(session)
        assertEquals(CarTestStep.NO_CAR, test.step)
        assertEquals(listOf("010C"), transport.sent.map { it.second }.filter { it.startsWith("01") || it.startsWith("2") })
        transport.silent = false
        test.turn(session)
        assertEquals(CarTestStep.ASKING, test.step)
    }

    @Test
    fun aNewConnectionGoesOnWhereTheLastOneBroke() = runTest {
        val (first, session) = connectTimed()
        first.car.car.standing = true
        val test = CarTest(hybrid = true, demo = false, { 0 }) { _, _ -> }
        repeat(4) { test.turn(session) }
        session.close()
        val before = test.results
        val (second, next) = connectTimed()
        second.car.car.standing = true
        second.sent.clear()
        repeat(60) { test.turn(next) }
        assertEquals(CarTestStep.RECORDING, test.step)
        assertEquals(before, test.results.take(before.size))
        assertTrue(CarQuestions.HYBRID.all { probe -> test.results.any { it.probe == probe } })
    }

    @Test
    fun anIncompleteListIsAskedForAgain() = runTest {
        val lists = ReadingLists()
        assertNull(lists.ask { "NO DATA\r\r>" })
        assertNull(lists.ask { null })
        assertTrue(0x0D in lists.ask { "NO DATA\r\r>" }!!, "after three tries the common ones have to do")
        val good = ReadingLists()
        assertEquals(setOf(0x0C, 0x0D), good.ask { "7E806410000180000\r\r>" })
    }

    @Test
    fun theFileHoldsWhatTheAdapterSent() {
        assertEquals("12.35,7E2,015B,7EA03415B92\n", CarTestText.line(12_350, charge, "7EA03415B92\r\r>"))
        assertEquals("1.00,7E2,015B,7EA10|7EA21\n", CarTestText.line(1_000, charge, "7EA10\r7EA21\r\r>"))
        assertEquals("1.00,7E2,015B,TIMEOUT|UNFINISHED\n", CarTestText.line(1_000, charge, "TIMEOUT"))
        val header = CarTestText.header("ES", "today", demo = true)
        assertTrue("DEMO" in header && "CC BY-SA 4.0" in header)
        val summary = CarTestText.summary(listOf(ProbeResult(charge, ProbeOutcome.ANSWERED, "92")), 3, CarTestEnd.STOPPED)
        assertTrue("015B Battery charge: Answered" in summary && "Not asked: 3" in summary, summary)
        assertTrue(summary.lines().filter { it.isNotEmpty() }.all { it.startsWith("#") })
    }
}
