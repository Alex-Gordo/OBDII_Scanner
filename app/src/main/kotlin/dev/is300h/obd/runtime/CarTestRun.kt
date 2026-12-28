package dev.is300h.obd.runtime

import dev.is300h.obd.cartest.CarTest
import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.cartest.CarTestText
import dev.is300h.obd.report.reportTime
import dev.is300h.obd.ui.CarTestState
import dev.is300h.obd.vehicle.VehicleProfile
import java.io.File

/** One recording: the test and its file. Everything is saved after each turn, so a killed app loses almost nothing. */
internal class CarTestRun(profile: VehicleProfile, private val demo: Boolean, private val now: () -> Long, private val file: File) {
    private val carName = profile.displayName
    private val startedMs = now()
    private val unsaved = StringBuilder(CarTestText.header(carName, reportTime(startedMs), demo))
    val test = CarTest(profile.hybridSupported, demo, now) { probe, raw -> unsaved.append(CarTestText.line(sinceStart(), probe, raw)) }

    fun note(text: String) {
        unsaved.append(CarTestText.note(sinceStart(), text))
    }

    /** False when the phone cannot write, for example because it is full. */
    fun save(): Boolean = runCatching { file.appendText(unsaved.toString()) }.onSuccess { unsaved.clear() }.isSuccess

    fun close(end: CarTestEnd) {
        unsaved.append(CarTestText.summary(test.results, test.left, end))
        save()
    }

    /** Null while the test should go on. */
    fun due(): CarTestEnd? = when {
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
        recorded = test.recorded,
        results = test.results,
        ended = null,
    )

    private fun sinceStart() = now() - startedMs

    companion object {
        const val LONGEST_MS = 2 * 60 * 60_000L
    }
}
