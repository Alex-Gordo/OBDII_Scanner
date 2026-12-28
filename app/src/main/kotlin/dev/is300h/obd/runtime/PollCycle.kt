package dev.is300h.obd.runtime

import dev.is300h.obd.elm.Elm327Session
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.pid.Mode01Decoder
import dev.is300h.obd.pid.VoltageTrend
import dev.is300h.obd.session.DashboardPoller
import dev.is300h.obd.session.DiagnosticPoller
import dev.is300h.obd.session.DriveSampler
import dev.is300h.obd.ui.AppScreen
import dev.is300h.obd.ui.withoutLiveReadings
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.update

/** One connection's round of readings, repeated by [PollLoop]. */
internal class PollCycle(private val core: RuntimeCore, session: Elm327Session, private val parts: PollParts) {
    private val _state = core.state
    private val dash = DashboardPoller(session)
    private val drive = DriveSampler(session)
    private val diag = DiagnosticPoller(session)
    private val hybridReadings = HybridReadings(core, session, parts)
    private val sensors = SensorReadings(core, session)
    private val voltageTrend = VoltageTrend()
    private var dtcTick = 0
    private var codesAsked = false

    /** A battery test shows no tach, and needs its block voltages as often as possible. */
    private val showsTach: Boolean get() = parts.engine.foreground && !parts.health.runs

    suspend fun read() {
        val screen = _state.value.screen
        val followDrive = parts.engine.followsDrive()
        var speedAtMs = core.now()
        val speedRead = { speedAtMs = core.now() }
        var live = dash.poll(_state.value.live, drive.takeIf { followDrive }, showsTach, speedRead) { sample ->
            _state.update { it.copy(live = sample) }
        }
        live = diag.pollTripPids(live)
        voltageTrend.add(core.now(), live.controlModuleVoltage)
        _state.update { it.copy(live = live, voltageTrend = voltageTrend.snapshot()) }
        val reading = hybridReadings.read(screen, followDrive)
        val hybrid = reading.hybrid
        _state.update { it.copy(hybrid = hybrid) }
        parts.health.record(hybrid)
        parts.trips.add(live, hybrid, packIsNew = reading.isNew, speedAtMs = speedAtMs)
        parts.trips.showLive()
        parts.log.append(live, hybrid)
        dtcTick++
        if (dtcTick % 8 == 0 || (screen == AppScreen.SENSORS && !codesAsked)) readDtcs()
        parts.alerts.evaluate(live, hybrid)
        sensors.read(screen)
    }

    private suspend fun readDtcs() {
        codesAsked = true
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

    /** One engine speed reading in the middle of the pause, so the tach keeps moving. */
    private suspend fun followRpm(pauseMs: Long) {
        delay(pauseMs / 2)
        val live = dash.pollRpm(_state.value.live)
        _state.update { it.copy(live = live) }
        delay(pauseMs / 2)
    }
}
