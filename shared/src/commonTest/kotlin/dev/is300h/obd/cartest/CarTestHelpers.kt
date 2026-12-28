package dev.is300h.obd.cartest

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.session.TimedTransport
import kotlin.test.assertEquals
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime

@OptIn(ExperimentalCoroutinesApi::class)
internal fun TestScope.newTest(hybrid: Boolean = true) = CarTest(hybrid, demo = false, { currentTime }) { _, _ -> }

/** At least one turn, and as many as it takes to get to [step]. */
internal suspend fun CarTest.turnUntil(session: Elm327Session, step: CarTestStep) {
    repeat(100) { if (this.step != step || it == 0) turn(session) }
    assertEquals(step, this.step)
}

/** Parks the car or lets it drive, and forgets what was sent so far. */
internal fun TimedTransport.park(parked: Boolean = true) {
    car.car.standing = parked
    sent.clear()
}

internal fun TimedTransport.asked() = sent.map { it.second }.filter { !it.startsWith("AT") }
