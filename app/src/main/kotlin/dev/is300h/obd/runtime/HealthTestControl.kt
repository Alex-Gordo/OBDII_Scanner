package dev.is300h.obd.runtime

import dev.is300h.obd.health.BatteryHealthSession
import dev.is300h.obd.health.HealthPhase
import dev.is300h.obd.health.HealthScore
import dev.is300h.obd.pid.HybridSnapshot
import dev.is300h.obd.ui.AppScreen
import kotlinx.coroutines.flow.update

/** The guided battery test and its report. */
internal class HealthTestControl(private val core: RuntimeCore) {
    private val store = core.store
    private val now = core.now
    private val _state = core.state
    val session = BatteryHealthSession()

    val runs: Boolean get() = session.phase != HealthPhase.IDLE && session.phase != HealthPhase.DONE

    fun record(hybrid: HybridSnapshot) {
        if (!runs) return
        session.record(now(), hybrid)
        showPhase()
    }

    fun start() {
        session.start()
        _state.update {
            it.copy(healthPhase = session.phase, healthInstruction = session.instruction(), screen = AppScreen.HEALTH)
        }
    }

    fun advance() {
        if (session.phase == HealthPhase.IDLE) return
        session.advance()
        showPhase()
        if (session.phase == HealthPhase.DONE) saveHealthReport()
    }

    /** A test left open would mix this car's readings with those of the next connection. */
    fun cancel() {
        if (session.phase == HealthPhase.IDLE) return
        session.cancel()
        showPhase()
    }

    /** Without the connection there is nothing left to measure, and a later one may be another car. */
    fun stopUnfinished() {
        if (!runs) return
        cancel()
        _state.update { it.copy(healthInstruction = "The connection ended, so the test stopped. Connect and start again.") }
    }

    private fun saveHealthReport() {
        val report = session.buildReport(
            id = "health_${now()}",
            nowMs = now(),
            profileId = _state.value.profile.id,
            demo = core.link.isDemo,
        )
        if (report.score == null) {
            _state.update {
                it.copy(
                    lastHealth = report,
                    healthInstruction = HealthScore.NOT_ENOUGH_DATA,
                    status = HealthScore.NOT_ENOUGH_DATA,
                )
            }
            return
        }
        if (!report.demo) store.saveHealth(report)
        _state.update {
            it.copy(
                healthReports = store.loadHealth(),
                lastHealth = report,
                status = if (report.demo) "Demo health score ${report.score}, not saved" else "Health score ${report.score}",
            )
        }
    }

    private fun showPhase() =
        _state.update { it.copy(healthPhase = session.phase, healthInstruction = session.instruction()) }
}
