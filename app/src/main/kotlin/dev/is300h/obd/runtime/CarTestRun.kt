package dev.is300h.obd.runtime

import dev.is300h.obd.cartest.CarTest
import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.cartest.CarTestStep
import dev.is300h.obd.cartest.CarTestText
import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.CarTestState
import dev.is300h.obd.vehicle.VehicleProfile
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

/** One recording: the test and its file. Everything is saved after each turn, so a killed app loses almost nothing. */
internal class CarTestRun(profile: VehicleProfile, val demo: Boolean, private val now: () -> Long, private val file: File) {
    private val carName = profile.displayName
    private val startedMs = now()
    private val unsaved = StringBuilder(CarTestText.header(carName, reportTime(startedMs), demo))
    val test = CarTest(profile.hybridSupported, demo, now) { probe, raw -> unsaved.append(CarTestText.line(sinceStart(), probe, raw)) }

    /** For the notification, because the screen may be off when the parked part ends. */
    val notice: String
        get() = when (test.step) {
            CarTestStep.ASKING -> "Stay parked. Asking the car everything once."
            CarTestStep.NO_CAR -> "No answer from the car. Is it in READY?"
            CarTestStep.NO_SPEED, CarTestStep.TOO_SLOW, CarTestStep.RECORDING -> "You can drive. Recording the car test."
            CarTestStep.CATCHING_UP, CarTestStep.MOVING -> "Recording the car test."
        }

    fun note(text: String) {
        unsaved.append(CarTestText.note(sinceStart(), text))
    }

    /** False when the phone cannot write, for example because it is full. */
    fun save(): Boolean = runCatching { file.appendText(unsaved.toString()) }.onSuccess { unsaved.clear() }.isSuccess

    fun close(end: CarTestEnd) {
        if (test.leftOut > 0) note("Left out, because the adapter is too slow: ${test.leftOut}")
        unsaved.append(CarTestText.summary(test.results, test.left, end))
        save()
    }

    /** Takes turns with the live readings until the test has to end. */
    suspend fun record(session: Elm327Session, pauseMs: Long, onTurn: () -> Unit): CarTestEnd {
        while (true) {
            try {
                test.turn(session)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (t: Throwable) {
                note("failed: ${t.message}")
                delay(1_000)
            }
            if (!save()) return CarTestEnd.NOT_SAVED
            due()?.let { return it }
            onTurn()
            delay(pauseMs)
        }
    }

    /** Null while the test should go on. */
    private fun due(): CarTestEnd? = when {
        sinceStart() >= LONGEST_MS -> CarTestEnd.LONG_ENOUGH
        now() - test.heardAtMs >= CarTestControl.PATIENCE_MS -> CarTestEnd.QUIET
        else -> null
    }

    fun show(before: CarTestState) = before.copy(
        running = true,
        step = test.step,
        demo = demo,
        carName = carName,
        startedMs = startedMs,
        elapsedMs = sinceStart(),
        left = test.left,
        leftOut = test.leftOut,
        recorded = test.recorded,
        results = test.results,
        ended = null,
    )

    private fun sinceStart() = now() - startedMs

    companion object {
        const val LONGEST_MS = 2 * 60 * 60_000L
    }
}
