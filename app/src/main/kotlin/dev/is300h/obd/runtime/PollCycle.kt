package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.VoltageTrend
import dev.is300h.obd.session.DashboardPoller
import dev.is300h.obd.session.DiagnosticPoller
import dev.is300h.obd.session.DriveSampler
import dev.is300h.obd.session.LinkPace
import dev.is300h.obd.session.StandardReader
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.withoutLiveReadings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update

/** One connection's round of readings, repeated by [PollLoop]. */
internal class PollCycle(private val core: RuntimeCore, private val session: Elm327Session, private val parts: PollParts) {
    private val _state = core.state
    private val reader = StandardReader(session)
    private val dash = DashboardPoller(session, reader)
    private val drive = DriveSampler(session, reader)
    private val diag = DiagnosticPoller(session, reader)
    private val hybridReadings = HybridReadings(core, session, parts, reader)
    private val away = CarAway(core, session, parts)
    private val pace = LinkPace(core.now)
    private val sensors = SensorReadings(core, session)
    private val voltageTrend = VoltageTrend()
    private var rounds = 0
    private var codesReadMs: Long? = null

    /** A battery test shows no tach, and needs its block voltages as often as possible. */
    private val showsTach: Boolean get() = parts.engine.foreground && !parts.health.runs

    suspend fun read() {
        core.keeper.roundStarts()
        val screen = _state.value.screen
        val followDrive = parts.engine.followsDrive()
        var speedAtMs = core.now()
        val speedRead = { speedAtMs = core.now() }
        var live = dash.poll(_state.value.live, drive.takeIf { followDrive }, showsTach, speedRead) { sample ->
            _state.update { it.copy(live = sample) }
        }
        away.note(answered = dash.carAnswered, silent = dash.carSilent)
        if (dash.carSilent) return showNoAnswer(live)
        live = diag.pollTripPids(live, follow = followDrive || showsTach, onSpeedRead = speedRead)
        voltageTrend.add(core.now(), live.controlModuleVoltage)
        _state.update { it.copy(live = live, voltageTrend = voltageTrend.snapshot()) }
        val reading = hybridReadings.read(screen, followDrive, showsTach)
        val hybrid = reading.hybrid
        _state.update { it.copy(hybrid = hybrid) }
        parts.health.record(hybrid)
        parts.trips.add(live, hybrid, packIsNew = reading.isNew, speedAtMs = speedAtMs)
        parts.trips.showLive()
        parts.log.append(live, hybrid)
        if (codesDue(screen)) readDtcs()
        parts.alerts.evaluate(live, hybrid)
        sensors.read(screen)
        if (!core.link.isDemo && pace.hasSlowedDown(session)) core.link.transport?.requestFastLink()
    }

    /** The adapter works and the car says nothing. The other questions would only take time, and old values are not true any more. */
    private fun showNoAnswer(live: Mode01Decoder.LiveSample) {
        hybridReadings.reset()
        _state.update { it.withoutLiveReadings().copy(live = live) }
        parts.trips.add(live, HybridSnapshot())
        parts.log.append(live, HybridSnapshot())
    }

    /** Returns at once while the car is on, otherwise when it answers again. */
    suspend fun waitWhileCarIsOff() = away.waitIfOff()

    /** The live readings come first. Codes change rarely, so after the first look once a minute is enough. */
    private fun codesDue(screen: AppScreen): Boolean {
        rounds++
        val last = codesReadMs ?: return rounds >= FIRST_CODES_ROUND || screen == AppScreen.SENSORS
        return core.now() - last >= CODES_EVERY_MS
    }

    private suspend fun readDtcs() {
        codesReadMs = core.now()
        val read = diag.readDtcs(_state.value.profile)
        val lightOn = diag.readLight()
        _state.update {
            it.copy(checks = it.checks.withLight(lightOn).copy(codesRead = true), lastDtcs = read.knownCodes(it.lastDtcs), dtcsIncomplete = read.incomplete.isNotEmpty())
        }
    }

    fun failed(error: Throwable) {
        hybridReadings.reset()
        _state.update { it.withoutLiveReadings().copy(status = "Poll error: ${error.message}") }
        // Count the gap as "no data" instead of filling it in from the next reading.
        parts.trips.add(Mode01Decoder.LiveSample(), HybridSnapshot())
    }

    suspend fun pause() {
        val pause = if (_state.value.profile.hasCentralGateway) 400L else 250L
        when {
            parts.engine.followsDrive() -> followDrive(pause)
            showsTach -> followRpm(pause)
            else -> delay(pause)
        }
    }

    /** Spend the pause between poll cycles on speed and pedal. A gateway car gets one reading, not two. */
    private suspend fun followDrive(pauseMs: Long) {
        val readings = if (_state.value.profile.hasCentralGateway) 1 else 2
        repeat(readings) {
            delay(pauseMs / (readings + 1))
            val live = drive.poll(_state.value.live)
            _state.update { it.copy(live = live) }
        }
        delay(pauseMs / (readings + 1))
    }

    /** Engine speed during the pause, so the tach keeps moving. Twice for a car that needs few requests otherwise. */
    private suspend fun followRpm(pauseMs: Long) {
        val readings = if (reader.faster) 2 else 1
        repeat(readings) {
            delay(pauseMs / (readings + 1))
            val live = dash.pollRpm(_state.value.live)
            _state.update { it.copy(live = live) }
        }
        delay(pauseMs / (readings + 1))
    }

    private companion object {
        const val FIRST_CODES_ROUND = 8
        const val CODES_EVERY_MS = 60_000L
    }
}
