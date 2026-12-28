package dev.is300h.obd.runtime

import dev.is300h.obd.cartest.CarTestEnd
import dev.is300h.obd.store.CarTestFiles
import dev.is300h.obd.ui.CarTestState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** "Test my car": records from the start button until it is stopped or nothing comes any more, also across a lost link. */
internal class CarTestControl(private val core: RuntimeCore) {
    private val files = CarTestFiles(core.context)
    private val awake = StayAwake(core)
    private var run: CarTestRun? = null
    private var job: Job? = null
    private var giveUp: Job? = null

    val runs: Boolean get() = run != null

    fun start() {
        if (runs || core.link.session == null) return
        val profile = core.state.value.profile
        val demo = core.link.isDemo
        val started = CarTestRun(profile, demo, core.now, files.create(profile.id, core.now(), demo))
        if (!started.save()) return show { it.copy(ended = CarTestEnd.NOT_SAVED.text) }
        run = started
        if (!demo) awake.start(CarTestRun.LONGEST_MS)
        show(started::show)
        resume()
    }

    /** A connection is open. Goes on with a test that lost the last one. */
    fun resume() {
        val current = run ?: return
        val session = core.link.session ?: return
        giveUp?.cancel()
        giveUp = null
        show { it.copy(linkLost = false) }
        job?.cancel()
        job = core.scope.launch {
            val pauseMs = if (core.state.value.profile.hasCentralGateway) 400L else 150L
            while (true) {
                try {
                    current.test.turn(session)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (t: Throwable) {
                    current.note("failed: ${t.message}")
                    delay(1_000)
                }
                val end = if (current.save()) current.due() else CarTestEnd.NOT_SAVED
                if (end != null) return@launch finish(end)
                show(current::show)
                delay(pauseMs)
            }
        }
    }

    /** The connection is closing. Without a new one within a few minutes the test ends. */
    fun pause() {
        val current = run ?: return
        job?.cancel()
        job = null
        if (giveUp?.isActive == true) return
        current.note("adapter lost")
        current.save()
        show { it.copy(linkLost = true) }
        giveUp = core.scope.launch {
            delay(PATIENCE_MS)
            finish(CarTestEnd.LINK_LOST)
        }
    }

    fun stop() = finish(CarTestEnd.STOPPED)

    fun finish(end: CarTestEnd = CarTestEnd.DISCONNECTED) {
        val current = run ?: return
        run = null
        current.close(end)
        awake.stop()
        show { current.show(it).copy(running = false, linkLost = false, ended = end.text, saved = files.saved()) }
        core.state.update { it.copy(status = if (end == CarTestEnd.NOT_SAVED) "Car test stopped" else "Car test saved") }
        job?.cancel()
        giveUp?.cancel()
        job = null
        giveUp = null
    }

    private fun show(change: (CarTestState) -> CarTestState) =
        core.state.update { it.copy(checks = it.checks.copy(carTest = change(it.checks.carTest))) }

    companion object {
        /** How long a silent car or a lost adapter may take to come back. */
        const val PATIENCE_MS = 5 * 60_000L
    }
}
